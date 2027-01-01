package com.github.karmadeb.locklogin.neo.api.cache;

import com.github.karmadeb.locklogin.neo.api.cache.container.CacheContainer;

import java.util.Optional;

/**
 * The cache manager provides multiple levels of cache
 * for multiple type of objects. However, it is not recommended
 * to abuse it in order to prevent overloading the cache
 * engine
 */
public interface CacheManager extends CacheContainer {

	/**
	 * Get the L1 cache level
	 * @return the cache level
	 */
	Optional<CacheLevel> getL1();

	/**
	 * Get the L2 cache level
	 * @return the cache level
	 */
	Optional<CacheLevel> getL2();

	/**
	 * Get the L3 cache level
	 * @return the cache level
	 */
	Optional<CacheLevel> getL3();
}
