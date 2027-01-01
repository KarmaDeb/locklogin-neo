package com.github.karmadeb.locklogin.neo.api.cache;

import com.github.karmadeb.locklogin.neo.api.cache.container.CacheContainer;

/**
 * The cache level specifies only a specific
 * cache level abstraction. It does not provide any
 * "custom" method as all the cache levels are expected
 * to support the same calls
 */
public interface CacheLevel extends CacheContainer {
}
