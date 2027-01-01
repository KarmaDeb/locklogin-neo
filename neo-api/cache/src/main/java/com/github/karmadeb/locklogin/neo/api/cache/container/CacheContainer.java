package com.github.karmadeb.locklogin.neo.api.cache.container;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Range;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * The cache container allows to check for cache values
 * and their existence
 */
public interface CacheContainer {

	/**
	 * Get if the cache key exists
	 * @param key the key to check for
	 * @return if the key exists
	 */
	CompletableFuture<Boolean> exists(final String key);

	/**
	 * Get a cache entry if present
	 * @param key the key to look for
	 * @param type the entry type
	 * @return the cache entry
	 * @param <T> the entry type
	 */
	<T> CompletableFuture<CacheEntry<T>> get(final @NotNull String key, final @NotNull EntryType<T> type);

	/**
	 * Put a cache entry
	 * @param key the key to write to
	 * @param type the entry type
	 * @param value the entry value
	 * @param expiry the entry expiry time
	 * @param unit the expiry time unit
	 * @param <T> the entry type
	 */
	<T> void put(final String key,
				 final EntryType<T> type,
				 final T value,
				 final @Range(from = 1, to = Long.MAX_VALUE) int expiry,
				 final TimeUnit unit);

	/**
	 * Remove a cache entry
	 * @param key the entry key
	 */
	void evict(final String key);

	/**
	 * Clear the cache
	 */
	void clear();
}
