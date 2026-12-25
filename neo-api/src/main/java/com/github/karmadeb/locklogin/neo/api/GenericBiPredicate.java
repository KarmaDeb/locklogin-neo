package com.github.karmadeb.locklogin.neo.api;

import org.jetbrains.annotations.Contract;

import java.util.Objects;
import java.util.function.BiPredicate;

/**
 * The generic bi predicate acts as a wrapper for a
 * predicate which pre-checks the instance of an object
 * before calling the test function.
 * @param <G> the generic type
 * @param <P1> the first predicate parameter
 * @param <P2> the type
 */
public interface GenericBiPredicate<G, P1, P2 extends G> extends BiPredicate<P1, G> {

	Class<P2> type();

	/**
	 * Evaluates this predicate on the given arguments.
	 *
	 * @param p1 the first input argument
	 * @param p2 the second input argument
	 * @return {@code true} if the input arguments match the predicate,
	 * otherwise {@code false}
	 */
	boolean run(final P1 p1, final P2 p2);

	/**
	 * Evaluates this predicate on the given arguments.
	 *
	 * @param p1 the first input argument
	 * @param p2 the second input argument
	 * @return {@code true} if the input arguments match the predicate,
	 * otherwise {@code false}
	 */
	@Override
	default boolean test(final P1 p1, final G p2) {
		Class<P2> p2type = this.type();
		if (!p2type.isInstance(p2)) {
			return false;
		}

		P2 casted = p2type.cast(p2);
		return this.run(p1, casted);
	}

	/**
	 * Create a generic bi predicate
	 * @param type the predicate type
	 * @param predicate the predicate
	 * @return the generic predicate
	 * @param <G> the generic type
	 * @param <P1> the first predicate parameter
	 * @param <P2> the type
	 */
	@Contract("null, _ -> fail; _, null -> fail")
	static <G, P1, P2 extends G> GenericBiPredicate<G, P1, P2> generic(final Class<P2> type,
																	   final BiPredicate<P1, P2> predicate) {
		Objects.requireNonNull(type);
		Objects.requireNonNull(predicate);

		return new GenericBiPredicate<>() {
			@Override
			public Class<P2> type() {
				return type;
			}

			@Override
			public boolean run(final P1 p1, final P2 p2) {
				return predicate.test(p1, p2);
			}
		};
	}
}
