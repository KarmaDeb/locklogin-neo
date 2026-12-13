package com.github.karmadeb.locklogin.neo.common.updater;

import io.github.milkdrinkers.javasemver.Version;
import org.jspecify.annotations.NonNull;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.*;
import java.util.stream.Stream;

public record Update(Version version, String[] changelog, ZonedDateTime issuedAt, Impact impact) implements Comparable<Update> {

	/**
	 * Version impacts. Depending on the version impact, the plugin
	 * will behave different.
	 * Please note, accumulating different impact updates can result
	 * in a "virtual" impact state, for instance, accumulating too many
	 * irrelevant/soft updates may make the plugin consider that updating
	 * is critical, marking any update as {@link Impact#CRITICAL} in the
	 * process
	 */
	public enum Impact {
		/**
		 * Irrelevant/minor update. Irrelevant updates are
		 * mostly to not be frequently notified, instead, they
		 * are notified only once at each server startup, and
		 * administrators are notified only once after they
		 * join the server for each server startup.
		 */
		IRRELEVANT(0.01f),
		/**
		 * Soft/normal update. Soft updates are frequently notified
		 * in server console, but administrators are still notified
		 * only once after they join the server for each server startup
		 */
		SOFT(0.15f),
		/**
		 * Pending update, exactly the same as {@link #CRITICAL} but the
		 * updates will never mark themselves as so. Pending tells the plugin
		 * that the accumulation of "abandoned" updates reached the threshold
		 * the plugin considers safe to work on, and further update checks are
		 * considered to be "mandatory".
		 * The plugin will not auto update when pending, even though its behavior
		 * is very similar to what it happens when there's a critical update, with
		 * the difference of no periodical messages while playing asking to update.
		 */
		PENDING(1.f),
		/**
		 * Critical/mandatory update. Critical updates are notified
		 * frequently, and administrators are notified each time they
		 * join the server, each time they run a LockLogin command and
		 * periodically (about each hour).
		 * The plugin might end up updating himself after a long period
		 * without updating for the next server restart, although it's
		 * recommended to update immediately when a critical update comes
		 * out.
		 */
		CRITICAL(1.f);

		private final float weight;

		Impact(final float weight) {
			this.weight = weight;
		}

		public float weight() {
			return this.weight;
		}

		/**
		 * Calculate the impact of pending updates from a
		 * calculated update history
		 * @param history the history
		 * @return the accumulated impact
		 */
		public static Impact accumulate(final History history) {
			if (history.updated()) {
				// Being up to date is an impact of irrelevant (as there are also no updates)
				return Impact.IRRELEVANT;
			}

			NavigableSet<Update> updates = history.current()
					.map(history::since)
					.orElse(Collections.emptyNavigableSet());

			if (updates.isEmpty()) {
				return Impact.IRRELEVANT;
			}

			if (updates.stream().anyMatch(u -> u.impact.equals(Impact.CRITICAL))) {
				return Impact.CRITICAL;
			}

			ZonedDateTime now = ZonedDateTime.now(ZoneId.systemDefault());
			double score = updates.stream()
					.mapToDouble(u -> {
						long daysOld = Math.max(0L, Duration.between(u.issuedAt(), now).toDays());

						double ageBoost = 1.0 + Math.min(daysOld * 0.02, 0.50);
						return u.impact().weight() * ageBoost;
					}).sum();
			double streakFactor = 1.0 + Math.log1p(Math.max(0, updates.size() - 1)) * 0.25;
			double effectiveScore = score * streakFactor;

			if (effectiveScore >= Impact.PENDING.weight) {
				return Impact.PENDING;
			} else if (effectiveScore >= Impact.SOFT.weight) {
				return Impact.SOFT;
			}

			return Impact.IRRELEVANT;
		}

		/**
		 * Accumulate impacts to determine a new impact
		 * @param impacts the impacts to accumulate
		 * @return the accumulated impact
		 * @deprecated This method has some caveats, for instance,
		 * it allows calling it without arguments (which makes no sense)
		 * and does not allow to increase impact based on release date
		 * and now.
		 */
		@Deprecated
		public static Impact accumulate(final Impact... impacts) {
			double baseScore = Stream.of(impacts)
					.mapToDouble(Impact::weight)
					.sum();

			double streakFactor = 1.0 + Math.log1p(Math.max(0, impacts.length - 1)) * 0.25;
			double effectiveScore = baseScore * streakFactor;

			if (effectiveScore >= Impact.CRITICAL.weight) {
				return Impact.CRITICAL;
			} else if (effectiveScore >= Impact.SOFT.weight) {
				return Impact.SOFT;
			}

			return Impact.IRRELEVANT;
		}
	}

	/**
	 * Compares this object with the specified object for order.  Returns a
	 * negative integer, zero, or a positive integer as this object is less
	 * than, equal to, or greater than the specified object.
	 *
	 * <p>The implementor must ensure {@link Integer#signum
	 * signum}{@code (x.compareTo(y)) == -signum(y.compareTo(x))} for
	 * all {@code x} and {@code y}.  (This implies that {@code
	 * x.compareTo(y)} must throw an exception if and only if {@code
	 * y.compareTo(x)} throws an exception.)
	 *
	 * <p>The implementor must also ensure that the relation is transitive:
	 * {@code (x.compareTo(y) > 0 && y.compareTo(z) > 0)} implies
	 * {@code x.compareTo(z) > 0}.
	 *
	 * <p>Finally, the implementor must ensure that {@code
	 * x.compareTo(y)==0} implies that {@code signum(x.compareTo(z))
	 * == signum(y.compareTo(z))}, for all {@code z}.
	 *
	 * @param o the object to be compared.
	 * @return a negative integer, zero, or a positive integer as this object
	 * is less than, equal to, or greater than the specified object.
	 * @throws NullPointerException if the specified object is null
	 * @throws ClassCastException   if the specified object's type prevents it
	 *                              from being compared to this object.
	 * @apiNote It is strongly recommended, but <i>not</i> strictly required that
	 * {@code (x.compareTo(y)==0) == (x.equals(y))}.  Generally speaking, any
	 * class that implements the {@code Comparable} interface and violates
	 * this condition should clearly indicate this fact.  The recommended
	 * language is "Note: this class has a natural ordering that is
	 * inconsistent with equals."
	 */
	@Override
	public int compareTo(final @NonNull Update o) {
		return this.version.compareTo(o.version);
	}

	/**
	 * Indicates whether some other object is "equal to" this one.  In addition
	 * to the general contract of {@link Object#equals(Object) Object.equals},
	 * record classes must further obey the invariant that when
	 * a record instance is "copied" by passing the result of the record component
	 * accessor methods to the canonical constructor, as follows:
	 * <pre>
	 *     R copy = new R(r.c1(), r.c2(), ..., r.cn());
	 * </pre>
	 * then it must be the case that {@code r.equals(copy)}.
	 *
	 * @param obj the reference object with which to compare.
	 * @return {@code true} if this record is equal to the
	 * argument; {@code false} otherwise.
	 * @implSpec The implicitly provided implementation returns {@code true} if
	 * and only if the argument is an instance of the same record class
	 * as this record, and each component of this record is equal to
	 * the corresponding component of the argument; otherwise, {@code
	 * false} is returned. Equality of a component {@code c} is
	 * determined as follows:
	 * <ul>
	 *
	 * <li> If the component is of a reference type, the component is
	 * considered equal if and only if {@link
	 * Objects#equals(Object, Object)
	 * Objects.equals(this.c, r.c)} would return {@code true}.
	 *
	 * <li> If the component is of a primitive type, using the
	 * corresponding primitive wrapper class {@code PW} (the
	 * corresponding wrapper class for {@code int} is {@code
	 * java.lang.Integer}, and so on), the component is considered
	 * equal if and only if {@code
	 * PW.compare(this.c, r.c)} would return {@code 0}.
	 *
	 * </ul>
	 * <p>
	 * Apart from the semantics described above, the precise algorithm
	 * used in the implicitly provided implementation is unspecified
	 * and is subject to change. The implementation may or may not use
	 * calls to the particular methods listed, and may or may not
	 * perform comparisons in the order of component declaration.
	 * @see Objects#equals(Object, Object)
	 */
	@Override
	public boolean equals(final Object obj) {
		if (obj == this) return true;
		if (!(obj instanceof Update u)) return false;

		return this.version.equals(u.version);
	}

	/**
	 * Returns a hash code value for the record.
	 * Obeys the general contract of {@link Object#hashCode Object.hashCode}.
	 * For records, hashing behavior is constrained by the refined contract
	 * of {@link Record#equals Record.equals}, so that any two records
	 * created from the same components must have the same hash code.
	 *
	 * @return a hash code value for this record.
	 * @implSpec The implicitly provided implementation returns a hash code value derived
	 * by combining appropriate hashes from each component.
	 * The precise algorithm used in the implicitly provided implementation
	 * is unspecified and is subject to change within the above limits.
	 * The resulting integer need not remain consistent from one
	 * execution of an application to another execution of the same
	 * application, even if the hashes of the component values were to
	 * remain consistent in this way.  Also, a component of primitive
	 * type may contribute its bits to the hash code differently than
	 * the {@code hashCode} of its primitive wrapper class.
	 * @see Object#hashCode()
	 */
	@Override
	public int hashCode() {
		return this.version.hashCode();
	}
}
