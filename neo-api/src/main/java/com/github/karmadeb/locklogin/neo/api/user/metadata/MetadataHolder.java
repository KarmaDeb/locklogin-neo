package com.github.karmadeb.locklogin.neo.api.user.metadata;

import com.github.karmadeb.locklogin.neo.api.sneaky.SneakyConsumer;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Range;

import java.util.Objects;
import java.util.Optional;

/**
 * The metadata holder allows to update for a metadata
 * value in a thread-safe environment
 * @param <T> the data type
 */
public interface MetadataHolder<T> {

	/**
	 * Get the current value
	 * @return the value
	 */
	@NotNull
	Optional<T> get();

	/**
	 * Set the current value
	 * @param value the new value
	 */
	void set(final @NotNull T value);

	/**
	 * Remove the value
	 */
	void remove();

	/**
	 * Listen for any changes in the metadata holder.
	 * @param priority the consumer priority, lower values
	 *                 means run last
	 * @param consumer the consumer
	 */
	void listen(final @Range(from = 0, to = Long.MAX_VALUE) int priority,
				final SneakyConsumer<State<T>> consumer);

	/**
	 * The state holds the current state of the variable during
	 * an update. The state is meant to update the variable if needed
	 * by their listeners by "ignoring" the lock and atomicity in the
	 * metadata holder required for its thread-safety.
	 * @param <T> the state value type
	 */
	final class State<T> {

		private final T oldValue;
		private final MetadataHolder<T> holder;
		private T newValue;
		private boolean canceled = false;

		@Contract("_, _, null -> fail")
		public State(final T old, final T current, final MetadataHolder<T> holder) {
			this.oldValue = old;
			this.newValue = current;
			this.holder = Objects.requireNonNull(holder);
		}

		/**
		 * Get the old value
		 * @return the old value
		 */
		@Nullable
		public T oldValue() {
			return this.oldValue;
		}

		/**
		 * Get the new value
		 * @return the new value
		 */
		@Nullable
		public T newValue() {
			return this.newValue;
		}

		/**
		 * Get the metadata holder
		 * @return the metadata holder
		 */
		@NotNull
		public MetadataHolder<T> holder() {
			return this.holder;
		}

		/**
		 * Get if the operation has been canceled
		 * @return if the operation is canceled
		 */
		public boolean cancelled() {
			return this.canceled;
		}

		/**
		 * Set if the operation has been canceled
		 * @param status if the operation is canceled
		 */
		public void setCanceled(final boolean status) {
			this.canceled = status;
		}

		/**
		 * Set the new value
		 * @param value the new value
		 */
		@Contract("null -> fail")
		public void setNewValue(final T value) {
			this.newValue = Objects.requireNonNull(value);
		}

		/**
		 * Set the new value to be removed
		 */
		public void setRemoved() {
			this.newValue = null;
		}

		/**
		 * Get if the new value is to be removed
		 * @return if the value is to be removed
		 */
		public boolean isRemoved() {
			return this.newValue == null;
		}
	}
}
