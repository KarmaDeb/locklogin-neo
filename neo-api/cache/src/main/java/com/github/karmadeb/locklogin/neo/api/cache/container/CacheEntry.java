package com.github.karmadeb.locklogin.neo.api.cache.container;

import org.jetbrains.annotations.NotNull;

import java.io.InputStream;

/**
 * Represents an atomic cache entry in the
 * cache storage
 * @param <T> the entry type
 */
public interface CacheEntry<T> {

	/**
	 * Get the entry key
	 * @return the key
	 */
	@NotNull
	String key();

	/**
	 * Get the entry value
	 * @return the value
	 */
	@NotNull InputStream value();

	/**
	 * Get the java object type. This method opens a stream
	 * to the cache layer and builds back the java object
	 * @return the java object
	 */
	@NotNull
	T get();
}
