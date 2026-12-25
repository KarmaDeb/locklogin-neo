package com.github.karmadeb.locklogin.neo.api.protocol.updater.release;

import java.util.Objects;

/**
 * Represents a change on a release
 * @param id the change id
 * @param type the change type
 * @param raw the raw change line
 * @param reference the change reference, useful for tracking
 *                  changes from other updates
 */
public record Change(String id, Type type, String raw, Reference reference) {

	/**
	 * Represents a change on a release
	 * @param id the change id
	 * @param type the change type
	 * @param raw the raw change line
	 */
	public Change(final String id, final Type type, final String raw) {
		this(id, type, raw, null);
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
		if (!(obj instanceof Change change)) return false;

		return this.id == change.id && this.type.equals(change.type) &&
				this.raw.equalsIgnoreCase(change.raw);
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
		return Objects.hash(this.id, this.type, this.raw.toLowerCase());
	}

	/**
	 * Change type
	 */
	public enum Type {
		/**
		 * New feature
		 */
		ADD,
		/**
		 * Modified feature
		 */
		MOD,
		/**
		 * Deleted feature
		 */
		DEL
	}

	/**
	 * Represents a changelog reference, present usually only
	 * in {@link Change.Type#MOD} and {@link Change.Type#DEL}
	 * @param at the release version this change references to
	 * @param to the change this change references to
	 */
	public record Reference(Release at, Change to) {}
}
