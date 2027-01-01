package com.github.karmadeb.locklogin.neo.common.metadata;

import com.github.karmadeb.locklogin.neo.api.LockLogin;
import com.github.karmadeb.locklogin.neo.api.sneaky.SneakyConsumer;
import com.github.karmadeb.locklogin.neo.api.user.metadata.MetadataHolder;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Range;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock.ReadLock;
import java.util.concurrent.locks.ReentrantReadWriteLock.WriteLock;

public final class NeoMetadataHolder<T> implements MetadataHolder<T> {

	private final LockLogin<?> api = LockLogin.get();
	private final Object consumersLock = new Object();
	private final Object valueLock = new Object();
	private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
	private final AtomicReference<T> value = new AtomicReference<>();
	private final TreeSet<Listener<T>> consumers = new TreeSet<>();
	private final AtomicBoolean removed = new AtomicBoolean();

	/**
	 * Get the current value
	 *
	 * @return the value
	 */
	@Override
	public @NotNull Optional<T> get() {
		synchronized (valueLock) {
			ReadLock lock = this.lock.readLock();
			lock.lock();

			if (this.removed.get()) {
				return Optional.empty();
			}

			try {
				return Optional.ofNullable(this.value.get());
			} finally {
				lock.unlock();
			}
		}
	}

	/**
	 * Set the current value
	 *
	 * @param value the new value
	 */
	@Override
	public void set(final @NotNull T value) {
		this.set0(Objects.requireNonNull(value));
	}

	/**
	 * Remove the value
	 */
	@Override
	public void remove() {
		this.set0(null);
	}

	/**
	 * Listen for any changes in the metadata holder.
	 *
	 * @param priority the consumer priority, lower values
	 *                 means run last
	 * @param consumer the consumer
	 */
	@Override
	public void listen(final @Range(from = 0, to = Long.MAX_VALUE) int priority,
					   final SneakyConsumer<State<T>> consumer) {
		synchronized (consumersLock) {
			if (this.removed.get()) {
				return;
			}

			try {
				this.consumers.add(
						new Listener<>(priority, this.consumers.size(), consumer)
				);
			} finally {
				consumersLock.notifyAll();
			}
		}
	}

	private State<T> trigger(final T pre, final T curr) {
		synchronized (consumersLock) {
			try {
				State<T> state = new State<>(pre, curr, this);

				for (Listener<T> listener : this.consumers) {
					try {
						listener.consumer.accept(state);
					} catch (Exception ex) {
						api.platform().logger().error("Failed to process metadata holder state listener",
								ex);
					}
				}

				return state;
			} finally {
				consumersLock.notifyAll();
			}
		}
	}

	private void set0(final T v) {
		synchronized (valueLock) {
			WriteLock lock = this.lock.writeLock();
			lock.lock();

			if (this.removed.get()) {
				return;
			}

			try {
				T current = this.value.get();
				State<T> state = this.trigger(current, v);
				if (state.cancelled()) {
					return;
				}

				T result = state.newValue();
				this.value.set(result);

				if (result == null) {
					this.consumers.clear();
				}
			} finally {
				lock.unlock();
			}
		}
	}

	private record Listener<T>(int priority, int position, SneakyConsumer<State<T>> consumer) implements Comparable<Listener<?>> {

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
		public int compareTo(final @NotNull NeoMetadataHolder.Listener<?> o) {
			int p = Integer.compareUnsigned(o.priority, this.priority);
			if (p == 0) {
				return Integer.compareUnsigned(this.position, o.position);
			}

			return p;
		}
	}
}
