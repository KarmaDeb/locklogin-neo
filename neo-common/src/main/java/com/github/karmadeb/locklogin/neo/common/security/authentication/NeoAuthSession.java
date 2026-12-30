package com.github.karmadeb.locklogin.neo.common.security.authentication;

import com.github.karmadeb.locklogin.neo.api.LockLogin;
import com.github.karmadeb.locklogin.neo.api.NamespacedIdentity;
import com.github.karmadeb.locklogin.neo.api.agnostic.ServerPlatform;
import com.github.karmadeb.locklogin.neo.api.player.PlayerAdapter;
import com.github.karmadeb.locklogin.neo.api.security.authentication.AuthLayer;
import com.github.karmadeb.locklogin.neo.api.security.authentication.AuthLayer.Hook;
import com.github.karmadeb.locklogin.neo.api.security.authentication.AuthLayer.HookFailure;
import com.github.karmadeb.locklogin.neo.api.security.authentication.AuthLayer.Result;
import com.github.karmadeb.locklogin.neo.api.security.authentication.AuthSession;
import com.github.karmadeb.locklogin.neo.api.sneaky.SneakyBiConsumer;
import com.github.karmadeb.locklogin.neo.common.struct.SortedDuplexMap;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiConsumer;

public final class NeoAuthSession<T> implements AuthSession<T> {

	private static final String KICK_REASON_COMPROMISED = "LockLogin authentication pipe has been compromised";
	private static final String KICK_REASON_BROKEN = "LockLogin authentication pipe has been broken";
	private static final byte CANCEL = 1 << 1;
	private static final byte CANCEL_HARD = 1 << 2;

	private final Class<T> type;

	private final AtomicReference<AuthLayer<T>> layer = new AtomicReference<>();
	private final AtomicReference<Hook> master = new AtomicReference<>();
	private final AtomicReference<Hook> challenge = new AtomicReference<>();

	private final SortedDuplexMap<NamespacedIdentity, AuthLayer<T>> layers = new SortedDuplexMap<>();
	private final Set<NamespacedIdentity> disabled = new HashSet<>();
	private final Set<BiConsumer<Boolean, HookFailure>> handlers = new LinkedHashSet<>();
	private final CompletableFuture<Boolean> futureResult = new CompletableFuture<>();
	private final Set<SneakyBiConsumer<T, StateSnapshot>> hooks = ConcurrentHashMap.newKeySet();

	private volatile Thread executionThread;
	private T player;
	private boolean running = false;
	private int cancel = 1;

	private Boolean result;
	private HookFailure failure;
	private Stage stage = Stage.PENDING;

	@Contract("null -> fail")
	public NeoAuthSession(final Class<T> type) {
		this.type = Objects.requireNonNull(type);

		LockLogin<?> api = LockLogin.get();
		List<AuthLayer<?>> layers = api.authLayers().collect().stream()
				.filter(AuthLayer::autoRegister)
				.filter(layer -> layer.type().equals(this.type) || layer.type().equals(PlayerAdapter.class))
				.toList();

		for (AuthLayer<?> layer : sortTopologically(layers)) {
			this.add(layer);
		}
	}

	/**
	 * Subscribe for session state updates
	 *
	 * @param consumer the consumer
	 */
	@Override
	public void subscribe(final SneakyBiConsumer<T, StateSnapshot> consumer) {
		Objects.requireNonNull(consumer);
		if (this.result != null) {
			return;
		}

		this.hooks.add(consumer);
	}

	/**
	 * Get the active authentication layer
	 * on this session
	 *
	 * @return the current layer
	 */
	@Override
	public @NotNull Optional<AuthLayer<T>> layer() {
		return Optional.ofNullable(this.layer.get());
	}

	/**
	 * Get the current session stage
	 *
	 * @return the stage of the session
	 */
	@Override
	public @NotNull Stage stage() {
		if (this.result != null) {
			return Stage.FINISHED;
		}

		return this.stage;
	}

	/**
	 * Set the current session stage. Modifying this
	 * value when {@link #isDone()} is true does nothing
	 * as isDone being true forces {@link #stage()} to
	 * return {@link Stage#FINISHED}
	 *
	 * @param stage the current stage
	 */
	@Override
	public void stage(final @NotNull Stage stage) {
		Objects.requireNonNull(stage);
		if (this.result != null) {
			this.stage = Stage.FINISHED;
			return;
		}

		if (this.stage != stage) {
			AuthLayer<T> currentLayer = this.layer.get();
			Stage previous = this.stage;
			this.stage = stage;
			if (this.player != null) {
				notifySubscribers(this.player,
						new LayerStage(currentLayer, previous),
						new LayerStage(currentLayer, stage));
			}
		}
	}

	/**
	 * Get the session type. This is essentially required
	 * for in-runtime validation of player object type
	 * before calling to {@link #start(T)}. It's important
	 * to specify the object type correctly, for instance
	 * {@code org.bukkit.entity.Player.class} for Bukkit.
	 * Alternatively, you can use the experimental "neo-api-bridge"
	 * API to have a "centralized" way of interacting with players
	 * and the server object, even though it is not currently recommended
	 *
	 * @return the layer type
	 */
	@Override
	public @NotNull Class<T> type() {
		return this.type;
	}

	/**
	 * Add an authentication layer to run BEFORE the
	 * specified layer. If the "before" layer is not present,
	 * the authentication layer is put at the end of the queue
	 * instead, regardless the required layer being added later.
	 * Similar to {@link #add(AuthLayer)} this method returns only
	 * false when the layer is already in the session
	 *
	 * @param before the layer to add before of
	 * @param layer  the layer
	 * @return if the layer was added
	 */
	@Override
	public boolean add(final @NotNull NamespacedIdentity before, final @NotNull AuthLayer<?> layer) {
		if (running || this.result != null || this.layers.contains(layer.id()) || (!layer.type().equals(this.type) &&
				!layer.type().equals(PlayerAdapter.class)) ||
				LockLogin.get().authLayers().get(layer.id()).isEmpty()) {
			return false;
		}

		if (layer.type().equals(PlayerAdapter.class)) {
			// noinspection unchecked
			AuthLayer<PlayerAdapter> adapted = (AuthLayer<PlayerAdapter>) layer;
			ProxiedAuthLayer<T> proxied = new ProxiedAuthLayer<>(this.type, adapted);

			layers.insertBefore(before, layer.id(), proxied);
			return true;
		}

		// noinspection unchecked
		layers.insertBefore(before, layer.id(), (AuthLayer<T>) layer);
		return true;
	}

	/**
	 * Disables a layer. This method return method can
	 * safely be ignored, as it's purely informative,
	 * it indicates if the layer was already disabled or
	 * not registered (by returning false), and true if it
	 * was. It's important to note that layers cannot be removed
	 * from an auth session once added, but instead it can be
	 * disabled.
	 *
	 * @param layer the layer to disable
	 * @return if the layer was disabled
	 */
	@Override
	public boolean disable(final @NotNull NamespacedIdentity layer) {
		if (!this.layers.contains(layer)) {
			return false;
		}

		AuthLayer<?> authLayer = this.layers.get(layer);
		assert authLayer != null;

		if (authLayer.required()) {
			long requiredCount = this.layers.values().filter(AuthLayer::required).count();
			if (requiredCount == 1) {
				return false;
			}
		}

		return this.disabled.add(layer);
	}

	/**
	 * Enables a layer. This method return method can
	 * safely be ignored, as it's purely informative,
	 * it indicates if the layer was already enabled or
	 * not registered (by returning false), and true if it
	 * was not.
	 *
	 * @param layer the layer to enable
	 * @return if the layer was disabled
	 */
	@Override
	public boolean enable(final @NotNull NamespacedIdentity layer) {
		if (this.running || !this.layers.contains(layer)) {
			return false;
		}

		return this.disabled.remove(layer);
	}

	/**
	 * Get if a layer is currently disabled in this
	 * auth session. This method returns true regardless
	 * if the auth layer is not registered. For checking if a
	 * layer is unregistered see {@link #contains(NamespacedIdentity)}
	 *
	 * @param layer the layer to check for
	 * @return if the layer is disabled
	 */
	@Override
	public boolean disabled(final @NotNull NamespacedIdentity layer) {
		return !this.layers.contains(layer) || this.disabled.contains(layer);
	}

	/**
	 * Get if a layer is currently registered in this
	 * auth session. This method returns true regardless
	 * if the auth layer was disabled. For checking if a
	 * layer is disabled see {@link #disabled(NamespacedIdentity)}
	 *
	 * @param layer the layer to check for
	 * @return if the layer is registered
	 */
	@Override
	public boolean contains(final @NotNull NamespacedIdentity layer) {
		return this.layers.contains(layer);
	}

	/**
	 * Start the authentication process
	 *
	 * @param player the player to start the process for
	 */
	@Override
	public void start(final @NotNull T player) {
		Objects.requireNonNull(player);
		if (this.running || this.result != null) {
			return;
		}

		this.executionThread = Thread.currentThread();
		this.player = player;
		List<AuthLayer<T>> walker = new LinkedList<>(this.layers.values().toList());

		if (walker.isEmpty()) {
			return;
		}

		if (this.master.compareAndSet(null, new Hook()
				.onSuccess(() -> this.result = true)
				.onFailure(failure -> {
					this.result = false;
					this.failure = failure;
				}).always(() -> {
					this.master.set(null);
					transitionState(player, null, Stage.FINISHED);

					try {
						for (BiConsumer<Boolean, HookFailure> handler : this.handlers) {
							handler.accept(this.result, this.failure);
						}
					} finally {
						this.handlers.clear();
						this.running = false;
						this.futureResult.complete(this.result);
					}
				}))) {
			resolveWalker(player, false, walker, new HashSet<>(), this.master.get());
		}
	}

	/**
	 * Complete the session to success
	 */
	@Override
	public void success() {
		Hook master = this.master.get();
		Hook running = this.challenge.get();
		if (master == null || this.result != null) {
			return;
		}

		if (running != null) {
			running.cancel();
		}
		master.successful();
	}

	/**
	 * Complete the session at this very moment. This will stop any
	 * authentication process and set the session with the provided
	 * failure reason. To complete directly to success see {@link #success()}
	 *
	 * @param failure the failure reason
	 * @return if the session has been completed
	 */
	@Override
	public boolean complete(final @NotNull HookFailure failure) {
		Hook master = this.master.get();
		Hook running = this.challenge.get();

		if (master == null || this.result != null) {
			return false;
		}

		if (running != null) {
			running.cancel();
		}
		master.failure(failure);
		return true;
	}

	private void resolveWalker(final T player,
							   final boolean success,
							   final List<AuthLayer<T>> walker,
							   final Set<NamespacedIdentity> tested,
							   final Hook master) {
		if (this.result != null) {
			return;
		}

		if (walker.isEmpty()) {
			finishWalker(success, master);
			return;
		}

		AuthLayer<T> layer = walker.removeFirst();

		if (this.disabled.contains(layer.id())) {
			resolveWalker(player, success, walker, tested, master);
			return;
		}

		if (tested.contains(layer.id())) {
			if (walker.stream().allMatch(candidate -> tested.contains(candidate.id()))) {
				finishWalker(success, master);
				return;
			}

			walker.add(layer);
			resolveWalker(player, success, walker, tested, master);
			return;
		}

		if (!layer.test(player)) {
			tested.add(layer.id());
			if (walker.isEmpty()) {
				walker.add(layer);
			} else {
				walker.add(1, layer);
			}

			resolveWalker(player, success, walker, tested, master);
			return;
		}

		tested.clear();
		transitionState(player, layer, Stage.PENDING);

		Hook await = layer.challenge(player);
		this.challenge.set(await);

		await.onSuccess(() -> {
			if (walker.isEmpty()) {
				master.successful();
				return;
			}

			resolveWalker(player, true, walker, tested, master);
		}).onFailure(master::failure);
	}

	private void transitionState(final T player, final AuthLayer<T> layer, final Stage stage) {
		LayerStage previous = new LayerStage(this.layer.get(), this.stage);
		LayerStage current = new LayerStage(layer, stage);

		if (previous.equals(current)) {
			return;
		}

		this.layer.set(layer);
		this.stage = stage;
		notifySubscribers(player, previous, current);
	}

	private void notifySubscribers(final T player, final LayerStage from, final LayerStage to) {
		StateSnapshot snapshot = new StateSnapshot(from, to);
		for (SneakyBiConsumer<T, StateSnapshot> hook : this.hooks) {
			try {
				hook.accept(player, snapshot);
			} catch (Exception ex) {
				ServerPlatform.get().logger().error("Failed to notify authentication session subscriber", ex);
			}
		}
	}

	private static void finishWalker(final boolean success, final Hook master) {
		if (success) {
			master.successful();
		} else {
			master.failure(Result.KICK.reason(KICK_REASON_COMPROMISED));
		}
	}

	/**
	 * Add a handler for when the session completes the
	 * authentication. This method completes instantly if a
	 * result was already provided
	 *
	 * @param handler the handler
	 */
	@Override
	public NeoAuthSession<T> then(final @NotNull BiConsumer<Boolean, HookFailure> handler) {
		if (this.result != null) {
			wrapSafely(handler).accept(this.result, this.failure);
			return this;
		}

		this.handlers.add(wrapSafely(handler));
		return this;
	}

	/**
	 * Get the failure reason. This can be null
	 * in two cases:
	 * 1 - The session has not yet been run
	 * 2 - The session completed successful
	 *
	 * @return the failure reason
	 */
	@Override
	public @NotNull Optional<HookFailure> reason() {
		return Optional.ofNullable(this.failure);
	}

	/**
	 * Attempts to cancel execution of this task.  This method has no
	 * effect if the task is already completed or cancelled, or could
	 * not be cancelled for some other reason.  Otherwise, if this
	 * task has not started when {@code cancel} is called, this task
	 * should never run.  If the task has already started, then the
	 * {@code mayInterruptIfRunning} parameter determines whether the
	 * thread executing this task (when known by the implementation)
	 * is interrupted in an attempt to stop the task.
	 *
	 * <p>The return value from this method does not necessarily
	 * indicate whether the task is now cancelled; use {@link
	 * #isCancelled}.
	 *
	 * @param mayInterruptIfRunning {@code true} if the thread
	 *                              executing this task should be interrupted (if the thread is
	 *                              known to the implementation); otherwise, in-progress tasks are
	 *                              allowed to complete
	 * @return {@code false} if the task could not be cancelled,
	 * typically because it has already completed; {@code true}
	 * otherwise. If two or more threads cause a task to be cancelled,
	 * then at least one of them returns {@code true}. Implementations
	 * may provide stronger guarantees.
	 */
	@Override
	public boolean cancel(final boolean mayInterruptIfRunning) {
		if (this.isDone() || this.isCancelled()) {
			return false;
		}

		if (mayInterruptIfRunning) {
			this.cancel |= CANCEL_HARD;
			if (this.executionThread != null) {
				this.executionThread.interrupt();
			}
		} else {
			this.cancel |= CANCEL;
		}

		if (this.result == null) {
			this.result = false;
			this.failure = Result.KICK.reason(KICK_REASON_BROKEN);
			if (this.player != null) {
				transitionState(this.player, null, Stage.FINISHED);
			}
		}

		return true;
	}

	/**
	 * Returns {@code true} if this task was cancelled before it completed
	 * normally.
	 *
	 * @return {@code true} if this task was cancelled before it completed
	 */
	@Override
	public boolean isCancelled() {
		return (this.cancel & CANCEL) != 0 || (this.cancel & CANCEL_HARD) != 0;
	}

	/**
	 * Returns {@code true} if this task completed.
	 * <p>
	 * Completion may be due to normal termination, an exception, or
	 * cancellation -- in all of these cases, this method will return
	 * {@code true}.
	 *
	 * @return {@code true} if this task completed
	 */
	@Override
	public boolean isDone() {
		return this.result != null;
	}

	/**
	 * Waits if necessary for the computation to complete, and then
	 * retrieves its result.
	 *
	 * @return the computed result
	 * @throws CancellationException if the computation was cancelled
	 * @throws ExecutionException    if the computation threw an
	 *                               exception
	 * @throws InterruptedException  if the current thread was interrupted
	 *                               while waiting
	 */
	@Override
	public Boolean get() throws InterruptedException, ExecutionException {
		if (this.result != null) {
			return this.result;
		}

		return this.futureResult.get();
	}

	/**
	 * Waits if necessary for at most the given time for the computation
	 * to complete, and then retrieves its result, if available.
	 *
	 * @param timeout the maximum time to wait
	 * @param unit    the time unit of the timeout argument
	 * @return the computed result
	 * @throws CancellationException if the computation was cancelled
	 * @throws ExecutionException    if the computation threw an
	 *                               exception
	 * @throws InterruptedException  if the current thread was interrupted
	 *                               while waiting
	 * @throws TimeoutException      if the wait timed out
	 */
	@Override
	public Boolean get(final long timeout, final @NotNull TimeUnit unit) throws InterruptedException, ExecutionException, TimeoutException {
		if (this.result != null) {
			return this.result;
		}

		return this.futureResult.get(timeout, unit);
	}

	private static List<AuthLayer<?>> sortTopologically(final Collection<AuthLayer<?>> layers) {
		List<AuthLayer<?>> originalList = new ArrayList<>(layers);

		Map<NamespacedIdentity, AuthLayer<?>> layerMap = new LinkedHashMap<>();
		for (AuthLayer<?> layer : originalList) {
			layerMap.put(layer.id(), layer);
		}

		Map<NamespacedIdentity, Integer> inDegrees = new HashMap<>();
		Map<NamespacedIdentity, List<NamespacedIdentity>> graph = new HashMap<>();

		for (AuthLayer<?> layer : originalList) {
			inDegrees.put(layer.id(), 0);
		}

		for (AuthLayer<?> layer : originalList) {
			NamespacedIdentity uId = layer.id();
			for (NamespacedIdentity vId : layer.before()) {
				if (layerMap.containsKey(vId)) {
					graph.computeIfAbsent(uId, _ -> new ArrayList<>()).add(vId);
					inDegrees.put(vId, inDegrees.get(vId) + 1);
				}
			}
		}

		List<AuthLayer<?>> sortedResult = new ArrayList<>();
		Set<NamespacedIdentity> visited = new HashSet<>();

		while (sortedResult.size() < originalList.size()) {
			AuthLayer<?> nextNode = null;
			for (AuthLayer<?> layer : originalList) {
				NamespacedIdentity id = layer.id();
				if (!visited.contains(id) && inDegrees.getOrDefault(id, 0) == 0) {
					nextNode = layer;
					break;
				}
			}

			if (nextNode == null) {
				for (AuthLayer<?> layer : originalList) {
					if (!visited.contains(layer.id())) {
						sortedResult.add(layer);
						visited.add(layer.id());
					}
				}
				break;
			}

			sortedResult.add(nextNode);
			visited.add(nextNode.id());

			List<NamespacedIdentity> neighbors = graph.get(nextNode.id());
			if (neighbors != null) {
				for (NamespacedIdentity neighborId : neighbors) {
					inDegrees.put(neighborId, inDegrees.get(neighborId) - 1);
				}
			}
		}

		return sortedResult;
	}

	private static BiConsumer<Boolean, HookFailure> wrapSafely(final BiConsumer<Boolean, HookFailure> handler) {
		return (b, r) -> {
			try {
				handler.accept(b, r);
			} catch (Throwable ex) {
				throw new RuntimeException(ex);
			}
		};
	}
}
