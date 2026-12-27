package com.github.karmadeb.locklogin.neo.api.bukkit.observer.player;

import com.github.karmadeb.locklogin.neo.api.GenericBiPredicate;
import com.github.karmadeb.locklogin.neo.api.bukkit.observer.Observer;
import com.github.karmadeb.locklogin.neo.api.bukkit.observer.routine.Routine;
import com.github.karmadeb.locklogin.neo.api.bukkit.observer.routine.RoutineHandle;
import org.bukkit.Bukkit;
import org.bukkit.damage.DamageSource;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.player.PlayerEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.function.BiPredicate;

/**
 * The player observer allows to observe a player for specific
 * events and ticking behavior
 */
public final class PlayerObserver extends Observer<Player> {

	private static final GenericBiPredicate<Event, Player, EntityDamageByEntityEvent> DAMAGE_BY_ENTITY = GenericBiPredicate.generic(
			EntityDamageByEntityEvent.class,
			(player, event) -> {
				Entity who = event.getDamager();
				Entity to = event.getEntity();
				if (who instanceof DamageSource source && source.getCausingEntity() != null) {
					who = source.getCausingEntity();
				}

				return (who == null || who.getUniqueId().equals(player.getUniqueId())) ||
						to.getUniqueId().equals(player.getUniqueId());
			}
	);
	private static final GenericBiPredicate<Event, Player, EntityTargetLivingEntityEvent> TARGET_LIVING_ENTITY = GenericBiPredicate.generic(
			EntityTargetLivingEntityEvent.class,
			(player, event) -> {
				Entity who = event.getEntity();
				LivingEntity at = event.getTarget();

				return who.getUniqueId().equals(player.getUniqueId()) ||
						(at == null || at.getUniqueId().equals(player.getUniqueId()));
			}
	);
	private static final GenericBiPredicate<Event, Player, EntityEvent> ENTITY_EVENT = GenericBiPredicate.generic(
			EntityEvent.class,
			(player, event) -> {
				Entity ent = event.getEntity();
				return ent.getUniqueId().equals(player.getUniqueId());
			}
	);
	private static final GenericBiPredicate<Event, Player, PlayerEvent> PLAYER_EVENT = GenericBiPredicate.generic(
			PlayerEvent.class,
			(player, event) -> {
				Player ent = event.getPlayer();
				return ent.getUniqueId().equals(player.getUniqueId());
			}
	);

	private static final BiPredicate<Player, Event> PREDICATE = ((BiPredicate<Player, Event>)
			(_, event) -> event instanceof EntityEvent || event instanceof PlayerEvent)
			.or(DAMAGE_BY_ENTITY)
			.or(TARGET_LIVING_ENTITY)
			.or(ENTITY_EVENT)
			.or(PLAYER_EVENT);

	private final UUID player;

	private final Set<PlayerHandle> handles = ConcurrentHashMap.newKeySet();
	private final Listener dummy = new Listener() {};

	/**
	 * Create a new player observer
	 * @param handle the plugin handle
	 * @param player the player to observe
	 */
	@Contract("null, _ -> fail; _, null -> fail")
	public PlayerObserver(final JavaPlugin handle, final Player player) {
		super(handle);
		Objects.requireNonNull(player);

		this.player = player.getUniqueId();

		Bukkit.getPluginManager().registerEvent(PlayerQuitEvent.class, this.dummy, EventPriority.LOWEST, (_, generic) -> {
			if (generic instanceof PlayerQuitEvent event) {
				Player client = event.getPlayer();
				if (!client.getUniqueId().equals(this.player)) {
					return;
				}

				this.disconnect();
			}
		}, handle, false);
	}

	/**
	 * Get the observer attached entity
	 *
	 * @return the entity
	 */
	@Override
	public @NotNull Optional<Player> entity() {
		Player online = Bukkit.getPlayer(this.player);
		return Optional.ofNullable(online);
	}

	/**
	 * Get the observer type
	 *
	 * @return the type
	 */
	@Override
	public @NotNull Class<Player> type() {
		return Player.class;
	}

	/**
	 * Append a routine to the observer. This method returns an empty optional
	 * for "generic" events, for instance {@link PlayerEvent}.
	 *
	 * @param event   the event
	 * @param routine the routine
	 * @return the routine hook
	 */
	@Override
	public @NotNull <E extends Event> Optional<RoutineHandle<Player>> observe(final @NotNull Class<E> event,
																			  final @NotNull Routine<? super Player> routine) {
		synchronized (this.lock) {
			Optional<Player> entity = this.entity();

			if (event.isInterface() ||
					!this.plugin.isEnabled() ||
					entity.isEmpty()) {
				return Optional.empty();
			}

			PlayerHandle handle = new PlayerHandle(this, this.plugin, routine, this.handles);

			this.handles.add(handle);
			this.registerEvent(event, handle);

			return Optional.of(handle);
		}
	}

	/**
	 * Append a routine which runs each X amount of ticks. Keep in mind
	 * that: 1 second = 20 ticks
	 *
	 * @param ticks   the ticks
	 * @param routine the routine
	 * @return the attached routine handle
	 */
	@Override
	public @NotNull RoutineHandle<Player> onEach(final int ticks,
												 final @NotNull Routine<? super Player> routine) {
		synchronized (this.lock) {
			if (!this.plugin.isEnabled()) {
				throw new IllegalStateException("Cannot create an scheduled task on a disabled plugin");
			}

			PlayerHandle handle = new PlayerHandle(this, this.plugin, routine, this.handles);
			handle.task = Bukkit.getScheduler().runTaskTimer(this.plugin, this.taskRunner(handle), 0, ticks);
			this.handles.add(handle);

			return handle;
		}
	}

	/**
	 * Append a routine which runs each X amount of ticks, in a separate
	 * game master thread
	 *
	 * @param ticks   the ticks
	 * @param routine the routine
	 * @return the attached routine handle
	 */
	@Override
	public @NotNull RoutineHandle<Player> onEachAsync(final int ticks,
													  final @NotNull Routine<? super Player> routine) {
		synchronized (this.lock) {
			if (!this.plugin.isEnabled()) {
				throw new IllegalStateException("Cannot create an scheduled task on a disabled plugin");
			}

			PlayerHandle handle = new PlayerHandle(this, this.plugin, routine, this.handles);
			handle.task = Bukkit.getScheduler().runTaskTimerAsynchronously(this.plugin, this.taskRunner(handle), 0, ticks);
			this.handles.add(handle);

			return handle;
		}
	}

	/**
	 * Schedule a routine to run after the specified amount
	 * of ticks
	 *
	 * @param ticks   the ticks
	 * @param routine the routine
	 * @return the routine hook
	 */
	@Override
	public @NotNull RoutineHandle<Player> after(final int ticks,
												final @NotNull Routine<? super Player> routine) {
		synchronized (this.lock) {
			if (!this.plugin.isEnabled()) {
				throw new IllegalStateException("Cannot create a task on a disabled plugin");
			}

			PlayerHandle handle = new PlayerHandle(this, this.plugin, routine, this.handles);
			handle.task = Bukkit.getScheduler().runTaskLater(this.plugin, this.taskRunner(handle), ticks);
			this.handles.add(handle);

			return handle;
		}
	}

	/**
	 * Schedule a routine to run asynchronously after the
	 * specified amount of ticks
	 *
	 * @param ticks   the ticks
	 * @param routine the routine
	 * @return the routine hook
	 */
	@Override
	public @NotNull RoutineHandle<Player> afterAsync(final int ticks,
													 final @NotNull Routine<? super Player> routine) {
		synchronized (this.lock) {
			if (!this.plugin.isEnabled()) {
				throw new IllegalStateException("Cannot create a task on a disabled plugin");
			}

			PlayerHandle handle = new PlayerHandle(this, this.plugin, routine, this.handles);
			handle.task = Bukkit.getScheduler().runTaskLaterAsynchronously(this.plugin, this.taskRunner(handle), ticks);
			this.handles.add(handle);

			return handle;
		}
	}

	/**
	 * Disconnect the observer
	 */
	@Override
	public void disconnect() {
		synchronized (this.lock) {
			this.handles.forEach(PlayerHandle::cancel);
		}

		HandlerList.unregisterAll(this.dummy);
		if (this.future != null) {
			this.future.cancel(true);
		}

		Player online = Bukkit.getPlayer(player);
		if (online != null) {
			online.removeMetadata("locklogin:observer", this.plugin);
		}
	}

	private <T extends Event> void registerEvent(final Class<T> event, final PlayerHandle handle) {
		Bukkit.getPluginManager().registerEvent(event, handle, EventPriority.HIGHEST, (_, generic) -> {
			Player entity = this.entity().orElse(null);
			if (entity == null) {
				handle.cancel();
				return;
			}

			if (handle.paused() || handle.canceled()) {
				return;
			}

			T casted = event.cast(generic);
			if (!PREDICATE.test(entity, casted)) {
				return;
			}

			handle.run(entity);
		}, this.plugin, true);
	}

	private Runnable taskRunner(final PlayerHandle handle) {
		return () -> {
			Player entity = this.entity().orElse(null);
			if (entity == null) {
				handle.cancel();
				return;
			}

			if (handle.paused() || handle.canceled()) {
				return;
			}

			handle.run(entity);
		};
	}
}
