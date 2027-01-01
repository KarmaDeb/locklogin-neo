package com.github.karmadeb.locklogin.neo.common.metadata;

import com.github.karmadeb.locklogin.neo.api.LockLogin;
import com.github.karmadeb.locklogin.neo.api.agnostic.PlatformScheduler.Task;
import com.github.karmadeb.locklogin.neo.api.user.metadata.Metadata;
import com.github.karmadeb.locklogin.neo.api.user.metadata.MetadataHolder;
import com.github.karmadeb.locklogin.neo.api.user.metadata.MetadataType;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

public final class NeoMetadata implements Metadata {

	private final LockLogin<?> api = LockLogin.get();
	private final Map<String, Object> keyLocks = new ConcurrentHashMap<>();
	private final Map<String, Set<Entry>> entries = new ConcurrentHashMap<>();
	private final Map<String, AtomicReference<Task<Void>>> tasks = new ConcurrentHashMap<>();

	/**
	 * Get a metadata holder for the specified
	 * metadata type
	 *
	 * @param key    the metadata key
	 * @param type   the metadata type
	 * @param expiry the expiry time
	 * @param unit   the expiry time unit
	 * @return the metadata holder
	 */
	@Override @SuppressWarnings("unchecked")
	public @NotNull <T> MetadataHolder<T> get(final @NotNull String key,
											  final @NotNull MetadataType<T> type,
											  final int expiry,
											  final @NotNull TimeUnit unit) {
		Objects.requireNonNull(key);
		Objects.requireNonNull(type);
		Objects.requireNonNull(unit);

		Object lock = this.keyLocks.computeIfAbsent(key, _ -> new Object());
		synchronized (lock) {
			Set<Entry> entries = this.entries.computeIfAbsent(key, _ -> ConcurrentHashMap.newKeySet());
			for (Entry entry : entries) {
				if (Arrays.deepEquals(entry.type().types(), type.types())) {
					return (MetadataHolder<T>) entry.holder;
				}
			}

			MetadataHolder<T> holder = new NeoMetadataHolder<>();
			Entry instance = new Entry(type, holder);
			entries.add(instance);

			AtomicReference<Task<Void>> ref = this.tasks.computeIfAbsent(key, _ -> new AtomicReference<>());
			holder.listen(0, state -> {
				if (state.isRemoved()) {
					keyLocks.remove(key);
					entries.remove(instance);

					Task<Void> t = ref.get();
					if (t != null) {
						t.cancel();
					}
					return;
				}

				if (!state.cancelled()) {
					ref.set(api.platform().scheduler().runSync(() -> {
						keyLocks.remove(key);
						entries.remove(instance);
					}, expiry, unit));
				}
			});

			return holder;
		}
	}

	/**
	 * Get a metadata holder for the specified
	 * metadata type
	 *
	 * @param key  the metadata key
	 * @param type the metadata type
	 * @return the metadata holder
	 */
	@Override @SuppressWarnings("unchecked")
	public @NotNull <T> Optional<MetadataHolder<T>> get(final @NotNull String key, final @NotNull MetadataType<T> type) {
		Set<Entry> entries = this.entries.computeIfAbsent(key, _ -> ConcurrentHashMap.newKeySet());
		for (Entry entry : entries) {
			if (Arrays.deepEquals(entry.type().types(), type.types())) {
				return Optional.of((MetadataHolder<T>) entry.holder);
			}
		}

		return Optional.empty();
	}

	/**
	 * Clear all the metadata
	 */
	@Override
	public void clear() {
		this.keyLocks.clear();
		this.entries.clear();

		Iterator<Map.Entry<String, AtomicReference<Task<Void>>>> iterator = this.tasks.entrySet().iterator();
		while (iterator.hasNext()) {
			AtomicReference<Task<Void>> ref = iterator.next().getValue();
			Task<Void> task = ref.get();
			if (task != null) {
				task.cancel();
			}

			iterator.remove();
		}
	}

	private record Entry(MetadataType<?> type, MetadataHolder<?> holder) {

		public Entry {
			Objects.requireNonNull(type);
			Objects.requireNonNull(holder);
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
			if (!(obj instanceof Entry entry)) return false;

			return Arrays.deepEquals(this.type.types(), entry.type.types());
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
			return Arrays.deepHashCode(this.type().types());
		}
	}
}
