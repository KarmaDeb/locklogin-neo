package com.github.karmadeb.locklogin.neo.api.sneaky;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.function.BiConsumer;

/**
 * The sneaky bi consumer allows to execute a consumer which
 * at the moment of execution might or might not throw an
 * exception. The behavior is very similar to what a {@link BiConsumer}
 * allows to do, but it just also allows to throw exceptions
 * @param <P1> the parameter type
 */
@FunctionalInterface
public interface SneakyBiConsumer<P1, P2> {

	/**
	 * Execute the consumer
	 * @param param1 the consumer parameter 1
	 * @param param2 the consumer parameter 2
	 * @throws Exception if the consumer fails to execute
	 */
	void accept(final P1 param1, final P2 param2) throws Exception;

	/**
	 * Returns a composed {@code Consumer} that performs, in sequence, this
	 * operation followed by the {@code after} operation. If performing either
	 * operation throws an exception, it is relayed to the caller of the
	 * composed operation.  If performing this operation throws an exception,
	 * the {@code after} operation will not be performed.
	 *
	 * @param after the operation to perform after this operation
	 * @return a composed {@code Consumer} that performs in sequence this
	 * operation followed by the {@code after} operation
	 * @throws NullPointerException if {@code after} is null
	 */
	@Contract("null -> fail") @NotNull
	default SneakyBiConsumer<P1, P2> andThen(final SneakyBiConsumer<? super P1, ? super P2> after) {
		Objects.requireNonNull(after);
		return (p1, p2) -> {
			accept(p1, p2);
			after.accept(p1, p2);
		};
	}

	/**
	 * Normalize the sneaky consumer into a
	 * java's compatible consumer
	 * @return the normalized consumer
	 */
	@NotNull
	default BiConsumer<P1, P2> normalize() {
		return (p1, p2) -> {
			try {
				accept(p1, p2);
			} catch (Exception ex) {
				throw new RuntimeException(ex);
			}
		};
	}
}
