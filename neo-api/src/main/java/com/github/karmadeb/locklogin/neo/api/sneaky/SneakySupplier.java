package com.github.karmadeb.locklogin.neo.api.sneaky;

import org.jetbrains.annotations.NotNull;

import java.util.concurrent.Callable;
import java.util.function.Supplier;

/**
 * The sneaky supplier allows to execute a supplier which
 * at the moment of execution might or might not throw an
 * exception. The behavior is very similar to what a {@link Supplier}
 * allows to do, but it just also allows to throw exceptions
 * @param <P> the parameter type
 */
@FunctionalInterface
public interface SneakySupplier<P> extends Callable<P> {

	/**
	 * Get the element
	 * @return the element
	 * @throws Exception if the supplier fails to execute
	 */
	P get() throws Exception;

	/**
	 * Computes a result, or throws an exception if unable to do so.
	 *
	 * @return computed result
	 * @throws Exception if unable to compute a result
	 */
	@Override
	default P call() throws Exception {
		return this.get();
	}

	/**
	 * Normalize the sneaky consumer into a
	 * java's compatible consumer
	 * @return the normalized consumer
	 */
	@NotNull
	default Supplier<P> normalize() {
		return () -> {
			try {
				return get();
			} catch (Exception ex) {
				throw new RuntimeException(ex);
			}
		};
	}
}
