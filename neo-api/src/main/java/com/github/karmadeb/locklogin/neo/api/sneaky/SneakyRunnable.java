package com.github.karmadeb.locklogin.neo.api.sneaky;

import java.lang.Runnable;
import java.util.concurrent.Callable;

/**
 * The sneaky runnable allows to execute a runnable which
 * at the moment of execution might or might not throw an
 * exception. The behavior is very similar to what a {@link Runnable}
 * allows to do, but it just also allows to throw exceptions
 */
@FunctionalInterface
public interface SneakyRunnable extends Callable<Void> {

	/**
	 * Execute the operation
	 * @throws Exception if there is any problem during
	 * execution
	 */
	void run() throws Exception;

	/**
	 * Computes a result, or throws an exception if unable to do so.
	 *
	 * @return computed result
	 * @throws Exception if unable to compute a result
	 */
	@Override
	default Void call() throws Exception {
		this.run();
		return null;
	}
}
