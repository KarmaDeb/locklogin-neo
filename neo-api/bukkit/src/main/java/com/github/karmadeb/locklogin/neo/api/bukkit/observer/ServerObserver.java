package com.github.karmadeb.locklogin.neo.api.bukkit.observer;

import com.github.karmadeb.locklogin.neo.api.bukkit.observer.routine.Routine;
import com.github.karmadeb.locklogin.neo.api.bukkit.observer.routine.RoutineHandle;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The bukkit observer allows to observe the bukkit
 * platform
 */
public final class ServerObserver extends Observer<Server> {

	private final Set<ObserverHandle<?, ?>> handles = ConcurrentHashMap.newKeySet();

	/**
	 * Creates a new observer
	 *
	 * @param plugin the plugin observer
	 */
	@Contract("null -> fail")
	public ServerObserver(final JavaPlugin plugin) {
		super(plugin);
	}

	/**
	 * Get the observer attached entity
	 *
	 * @return the entity
	 */
	@Override
	public @NotNull Optional<Server> entity() {
		return Optional.of(Bukkit.getServer());
	}

	/**
	 * Get the observer type
	 *
	 * @return the type
	 */
	@Override
	public @NotNull Class<Server> type() {
		return Server.class;
	}

	/**
	 * Append a routine to the observer. This method returns an empty optional
	 * for "generic" events, for instance {@link Event}.
	 *
	 * @param event   the event
	 * @param routine the routine
	 * @return the routine hook
	 */
	@Override
	public @NotNull <E extends Event> Optional<RoutineHandle<Server, E>> observe(final @NotNull Class<E> event,
																				 final @NotNull Routine<Server, E> routine) {
		synchronized (this.lock) {
			if (event.isInterface() ||
					!this.plugin.isEnabled()) {
				return Optional.empty();
			}

			ObserverHandle<Server, E> handle = new ObserverHandle<>(this, this.plugin, routine, this.handles);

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
	public @NotNull RoutineHandle<Server, Server> onEach(final int ticks,
														 final @NotNull Routine<? super Server, ? super Server> routine) {
		synchronized (this.lock) {
			if (!this.plugin.isEnabled()) {
				throw new IllegalStateException("Cannot create an scheduled task on a disabled plugin");
			}

			ObserverHandle<Server, Server> handle = new ObserverHandle<>(this, this.plugin, routine, this.handles);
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
	public @NotNull RoutineHandle<Server, Server> onEachAsync(final int ticks,
															  final @NotNull Routine<? super Server, ? super Server> routine) {
		synchronized (this.lock) {
			if (!this.plugin.isEnabled()) {
				throw new IllegalStateException("Cannot create an scheduled task on a disabled plugin");
			}

			ObserverHandle<Server, Server> handle = new ObserverHandle<>(this, this.plugin, routine, this.handles);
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
	public @NotNull RoutineHandle<Server, Server> after(final int ticks,
														final @NotNull Routine<? super Server, ? super Server> routine) {
		synchronized (this.lock) {
			if (!this.plugin.isEnabled()) {
				throw new IllegalStateException("Cannot create an scheduled task on a disabled plugin");
			}

			ObserverHandle<Server, Server> handle = new ObserverHandle<>(this, this.plugin, routine, this.handles);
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
	public @NotNull RoutineHandle<Server, Server> afterAsync(final int ticks,
															 final @NotNull Routine<? super Server, ? super Server> routine) {
		synchronized (this.lock) {
			if (!this.plugin.isEnabled()) {
				throw new IllegalStateException("Cannot create an scheduled task on a disabled plugin");
			}

			ObserverHandle<Server, Server> handle = new ObserverHandle<>(this, this.plugin, routine, this.handles);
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
			this.handles.forEach(ObserverHandle::cancel);
		}

		if (this.future != null) {
			this.future.cancel(true);
		}
	}

	private <T extends Event> void registerEvent(final Class<T> event, final ObserverHandle<Server, T> handle) {
		Bukkit.getPluginManager().registerEvent(event, handle, EventPriority.HIGHEST, (_, generic) -> {
			if (handle.paused() || handle.canceled()) {
				return;
			}

			T casted = event.cast(generic);
			handle.run(casted);
		}, this.plugin, true);
	}

	private Runnable taskRunner(final ObserverHandle<Server, Server> handle) {
		return () -> {
			if (handle.paused() || handle.canceled()) {
				return;
			}

			handle.run(Bukkit.getServer());
		};
	}
}
