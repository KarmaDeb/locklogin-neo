package com.github.karmadeb.locklogin.neo.api.bukkit.observer.routine;

import com.github.karmadeb.locklogin.neo.api.bukkit.observer.Observer;
import org.jetbrains.annotations.NotNull;

/**
 * The routine handle allows to manage an attached
 * routine
 * @param <T> the entity type
 */
@SuppressWarnings("unused")
public interface RoutineHandle<T> {

	/**
	 * Get the routine observer
	 * @return the observer
	 */
	@NotNull
	Observer<T> observer();

	/**
	 * Get the attached routine
	 * @return the routine
	 */
	@NotNull
	Routine<? super T> routine();

	/**
	 * Resume the routine. Only works after
	 * {@link #pause()} has been called and the
	 * routine is not canceled
	 */
	void resume();

	/**
	 * Pauses the routine, unlike {@link #cancel()},
	 * this operation stops calling the routine behavior
	 * without removing it from the observer routines
	 */
	void pause();

	/**
	 * Cancels and removes the routine. If the routine is
	 * currently running this operation won't stop the running
	 * behavior, but on the next run it will. This operation
	 * cannot be undone
	 */
	void cancel();

	/**
	 * Get if the routine is currently paused
	 * @return if paused
	 */
	boolean paused();

	/**
	 * Get if the routine is currently canceled
	 * @return if canceled
	 */
	boolean canceled();

	/**
	 * Get if the routine is currently running
	 * @return if running
	 */
	boolean running();
}
