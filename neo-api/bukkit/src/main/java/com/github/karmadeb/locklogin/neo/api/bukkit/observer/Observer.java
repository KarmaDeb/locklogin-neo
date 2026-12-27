package com.github.karmadeb.locklogin.neo.api.bukkit.observer;

import com.github.karmadeb.locklogin.neo.api.bukkit.observer.player.PlayerObserver;
import com.github.karmadeb.locklogin.neo.api.bukkit.observer.routine.Routine;
import com.github.karmadeb.locklogin.neo.api.bukkit.observer.routine.RoutineHandle;
import com.github.karmadeb.locklogin.neo.api.bukkit.observer.server.ServerObserver;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.*;

/**
 * The observer behaves like a fast-event handler
 * for a specific entity. There's nothing the observer can do
 * that you can not with events, but the observer has a very
 * special ability. And handlers stop automatically as soon as
 * the bound entity disconnects. The only lack of the observer is
 * that you cannot cancel "events", which are called routines for
 * observers
 * @param <T> the observer bound entity type
 */
@SuppressWarnings("unused")
public abstract class Observer<T> {

	protected static final ScheduledExecutorService CHECKER = Executors.newSingleThreadScheduledExecutor();

	protected ScheduledFuture<?> future;
	protected final Object lock = new Object();
	protected final JavaPlugin plugin;

	/**
	 * Creates a new observer
	 * @param plugin the plugin observer
	 */
	@Contract("null -> fail")
	public Observer(final JavaPlugin plugin) {
		this.plugin = Objects.requireNonNull(plugin);

		this.future = CHECKER.scheduleAtFixedRate(() -> {
			if (plugin.isEnabled()) {
				return;
			}

			this.disconnect();
		}, 0, 5, TimeUnit.SECONDS);
	}

	/**
	 * Get the observer attached entity
	 * @return the entity
	 */
	@NotNull
	public abstract Optional<T> entity();

	/**
	 * Get the observer type
	 * @return the type
	 */
	@NotNull
	public abstract Class<T> type();

	/**
	 * Append a routine to the observer. This method returns an empty optional
	 * for "generic" events, for instance {@link org.bukkit.event.player.PlayerEvent}.
	 * @param event the event
	 * @param routine the routine
	 * @return the routine hook
	 * @param <E> the event type, bound to routine
	 */
	@NotNull
	public abstract <E extends Event> Optional<RoutineHandle<T>> observe(final @NotNull Class<E> event, final @NotNull Routine<? super T> routine);

	/**
	 * Append a routine which runs each X amount of ticks. Keep in mind
	 * that: 1 second = 20 ticks
	 * @param ticks the ticks
	 * @param routine the routine
	 * @return the attached routine handle
	 */
	@NotNull
	public abstract RoutineHandle<T> onEach(final int ticks, final @NotNull Routine<? super T> routine);

	/**
	 * Append a routine which runs each X amount of ticks, in a separate
	 * game master thread
	 * @param ticks the ticks
	 * @param routine the routine
	 * @return the attached routine handle
	 */
	@NotNull
	public abstract RoutineHandle<T> onEachAsync(final int ticks, final @NotNull Routine<? super T> routine);

	/**
	 * Schedule a routine to run after the specified amount
	 * of ticks
	 * @param ticks the ticks
	 * @param routine the routine
	 * @return the routine hook
	 */
	@NotNull
	public abstract RoutineHandle<T> after(final int ticks, final @NotNull Routine<? super T> routine);

	/**
	 * Schedule a routine to run asynchronously after the
	 * specified amount of ticks
	 * @param ticks the ticks
	 * @param routine the routine
	 * @return the routine hook
	 */
	@NotNull
	public abstract RoutineHandle<T> afterAsync(final int ticks, final @NotNull Routine<? super T> routine);

	/**
	 * Disconnect the observer
	 */
	public abstract void disconnect();

	/**
	 * Creates a new player observer
	 * @param owner the owning plugin
	 * @param player the player
	 * @return the player observer
	 */
	@Contract("null, _ -> fail; _, null -> fail")
	public static Observer<Player> forPlayer(final JavaPlugin owner, final Player player) {
		List<MetadataValue> observers = player.getMetadata("locklogin:observer");
		for (MetadataValue value : observers) {
			Plugin owning = value.getOwningPlugin();
		    if (!Objects.equals(owner, owning)) {
				continue;
			}

			Object raw = value.value();
			if (!(raw instanceof PlayerObserver playerObserver)) {
				continue;
			}

			return playerObserver;
		}

		PlayerObserver observer = new PlayerObserver(owner, player);
		player.setMetadata("locklogin:observer", new FixedMetadataValue(owner, observer));

		return observer;
	}

	/**
	 * Creates an observer for the server
	 * @param owner the owning plugin
	 * @return the server observer
	 */
	@Contract("null -> fail")
	public static Observer<Server> server(final JavaPlugin owner) {
		return new ServerObserver(owner);
	}
}
