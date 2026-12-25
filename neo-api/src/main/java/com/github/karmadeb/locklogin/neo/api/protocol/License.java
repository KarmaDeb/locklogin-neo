package com.github.karmadeb.locklogin.neo.api.protocol;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Unmodifiable;

import java.util.EnumSet;
import java.util.Objects;

/**
 * Represents a protocol license. The default and free license
 * is granted to "anonymous" and has a hardcoded set of grants.
 * Trying to modify this is useless, as this only serves as a
 * representation for local environment, the LockLogin protocol
 * server verifies the information.
 */
public record License(@NotNull String user, @NotNull EnumSet<Grant> grants) {

	/**
	 * Create a new license with the granted
	 * resources
	 * @param user the user the license is for
	 */
	@Contract("null -> fail")
	public License(final String user) {
		this(Objects.requireNonNull(user), Grant.GRANTED);
	}

	/**
	 * LockLogin protocol license grants. Essential
	 * grants are considered to be non-licensable, meaning
	 * they MUST be provided for free
	 */
	public enum Grant {
		UPDATER(true),
		BACKUP;

		public static final EnumSet<Grant> GRANTED = EnumSet.of(Grant.UPDATER);

		private final boolean essential;

		/**
		 * Create a new non-essential grant
		 */
		Grant() {
			this(false);
		}

		/**
		 * Create a new grant
		 * @param essential if the grant is essential
		 */
		Grant(final boolean essential) {
			this.essential = essential;
		}

		/**
		 * Get if the grant is granted
		 * @return if the grant is essential
		 */
		public boolean isEssential() {
			return this.essential;
		}
	}

	public static final License FREE = new License("anonymous");
}
