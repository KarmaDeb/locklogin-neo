package com.github.karmadeb.locklogin.neo.api.bukkit.observer.routine;

import org.jetbrains.annotations.NotNull;

/**
 * The routine allows to run specific code for when
 * a specific action happens on the server. This can be
 * for instance, when a player tries authentication, or
 * scheduling ticking tasks
 * @param <T> the object type
 */
@FunctionalInterface
public interface Routine<T> {

	/**
	 * Run the routine
	 * @param entity the attached entity
	 * @param handle the routine handle
	 * @throws Exception if there's a problem during routine
	 * execution
	 */
	void run(final @NotNull T entity, final @NotNull RoutineHandle<? extends T> handle) throws Exception;
}
