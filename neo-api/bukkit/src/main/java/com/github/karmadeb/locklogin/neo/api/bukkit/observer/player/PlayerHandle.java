package com.github.karmadeb.locklogin.neo.api.bukkit.observer.player;

import com.github.karmadeb.locklogin.neo.api.bukkit.observer.Observer;
import com.github.karmadeb.locklogin.neo.api.bukkit.observer.routine.Routine;
import com.github.karmadeb.locklogin.neo.api.bukkit.observer.routine.RoutineHandle;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.Set;
import java.util.logging.Level;

/**
 * The player handle allows to manage a {@link Routine} created by a
 * {@link PlayerObserver}
 */
public final class PlayerHandle implements RoutineHandle<Player>, Listener {

	public static final byte STATE_RUNNING = 0;
	public static final byte STATE_PAUSED = 1;
	public static final byte STATE_CANCELED = 2;

	private final Observer<Player> observer;
	private final JavaPlugin plugin;
	private final Routine<? super Player> routine;
	private final Set<? extends RoutineHandle<Player>> handlers;

	private byte state = STATE_RUNNING;

	BukkitTask task;

	/**
	 * Create a new player handle
	 * @param observer the observer
	 * @param plugin the plugin owning the handle
	 * @param routine the routine
	 * @param handlers the observer handlers set reference
	 */
	@Contract("null, _, _, _ -> fail; _, null, _, _ -> fail; _, _, null, _ -> fail; _, _, _, null -> fail")
	public PlayerHandle(final Observer<Player> observer,
						final JavaPlugin plugin,
						final Routine<? super Player> routine,
						final Set<? extends RoutineHandle<Player>> handlers) {
		this.observer = Objects.requireNonNull(observer);
		this.plugin = Objects.requireNonNull(plugin);
		this.routine = Objects.requireNonNull(routine);
		this.handlers = Objects.requireNonNull(handlers);
	}

	public void run(final Player player) {
		try {
			routine.run(player, this);
		} catch (Exception ex) {
			this.plugin.getLogger().log(Level.SEVERE, ex, () -> "Failed to execute routine");
		}
	}

	/**
	 * Get the routine observer
	 *
	 * @return the observer
	 */
	@Override
	public @NotNull Observer<Player> observer() {
		return this.observer;
	}

	/**
	 * Get the attached routine
	 *
	 * @return the routine
	 */
	@Override
	public @NotNull Routine<? super Player> routine() {
		return this.routine;
	}

	/**
	 * Resume the routine. Only works after
	 * {@link #pause()} has been called and the
	 * routine is not canceled
	 */
	@Override
	public void resume() {
		if (this.state != STATE_PAUSED) {
			return;
		}

		this.state = STATE_RUNNING;
	}

	/**
	 * Pauses the routine, unlike {@link #cancel()},
	 * this operation stops calling the routine behavior
	 * without removing it from the observer routines
	 */
	@Override
	public void pause() {
		if (this.state != STATE_RUNNING) {
			return;
		}

		this.state = STATE_PAUSED;
	}

	/**
	 * Cancels and removes the routine. If the routine is
	 * currently running this operation won't stop the running
	 * behavior, but on the next run it will. This operation
	 * cannot be undone
	 */
	@Override
	public void cancel() {
		this.state = STATE_CANCELED;

		try {
			HandlerList.unregisterAll(this);
			if (this.task != null) {
				this.task.cancel();
				this.task = null;
			}
		} finally {
			this.handlers.remove(this);
		}
	}

	/**
	 * Get if the routine is currently paused
	 *
	 * @return if paused
	 */
	@Override
	public boolean paused() {
		return this.state == STATE_PAUSED;
	}

	/**
	 * Get if the routine is currently canceled
	 *
	 * @return if canceled
	 */
	@Override
	public boolean canceled() {
		return this.state == STATE_CANCELED;
	}

	/**
	 * Get if the routine is currently running
	 *
	 * @return if running
	 */
	@Override
	public boolean running() {
		return this.state == STATE_RUNNING;
	}
}
