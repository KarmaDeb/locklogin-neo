package com.github.karmadeb.locklogin.neo.common.metadata;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * A simple in-memory map for objects with a
 * K-V attached mapping
 */
public final class VirtualMetadata<T> {

	private static final Map<Object, VirtualMetadata<?>> METADATA_MAP = new ConcurrentHashMap<>();

	private final AtomicBoolean closed = new AtomicBoolean(false);
	private final T entity;
	private final Map<String, Object> entries = new ConcurrentHashMap<>();

	private VirtualMetadata(final @NotNull T entity) {
		this.entity = entity;
	}

	/**
	 * Get if the metadata contains the key
	 * @param key the key to check for
	 * @return if the metadata value exists
	 */
	public boolean has(final String key) {
		if (this.closed.get()) {
			return false;
		}

		return this.entries.containsKey(key);
	}

	/**
	 * Get a value. If no key is present, or
	 * the type does not match, it returns an
	 * empty optional
	 * @param key the value key
	 * @param type the value type class
	 * @return the value
	 * @param <V> the value type
	 */
	@Contract("null, _ -> fail; _, null -> fail")
	public <V> Optional<V> get(final String key, final Class<V> type) {
		if (this.closed.get()) {
			return Optional.empty();
		}

		Objects.requireNonNull(key);
		Objects.requireNonNull(type);

		try {
			Object raw = this.entries.get(key);
			return Optional.ofNullable(type.cast(raw));
		} catch (ClassCastException _) {}

		return Optional.empty();
	}

	/**
	 * Set a value
	 * @param key the value key
	 * @param value the value
	 * @param <V> the value type
	 */
	@Contract("null, _ -> fail; _, null -> fail")
	public <V> void set(final String key, final V value) {
		if (this.closed.get()) {
			return;
		}

		Objects.requireNonNull(key);
		Objects.requireNonNull(value);

		this.entries.put(key, value);
	}

	/**
	 * Unset a value
	 * @param key the value key
	 */
	@Contract("null -> fail")
	public void unset(final String key) {
		if (this.closed.get()) {
			return;
		}

		Objects.requireNonNull(key);
		this.entries.remove(key);
	}

	/**
	 * Closes this stream and releases any system resources associated
	 * with it. If the stream is already closed then invoking this
	 * method has no effect.
	 *
	 * <p> As noted in {@link AutoCloseable#close()}, cases where the
	 * close may fail require careful attention. It is strongly advised
	 * to relinquish the underlying resources and to internally
	 * <em>mark</em> the {@code Closeable} as closed, prior to throwing
	 * the {@code IOException}.
	 */
	public void close() {
		if (this.closed.get()) {
			return;
		}

		this.closed.set(true);

		this.entries.clear();
		METADATA_MAP.remove(this.entity, this);
	}

	@Contract("null -> fail")
	@SuppressWarnings("unchecked")
	public static <B> VirtualMetadata<B> metadata(final B entity) {
		Objects.requireNonNull(entity);
		return (VirtualMetadata<B>) METADATA_MAP.computeIfAbsent(entity,
				_ -> new VirtualMetadata<>(entity));
	}
}
