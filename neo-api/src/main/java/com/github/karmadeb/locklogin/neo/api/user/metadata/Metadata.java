package com.github.karmadeb.locklogin.neo.api.user.metadata;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Range;

import java.util.Optional;
import java.util.concurrent.TimeUnit;

/**
 * Represents a user metadata
 */
public interface Metadata {

	/**
	 * Get a metadata holder for the specified
	 * metadata type
	 * @param key the metadata key
	 * @param type the metadata type
	 * @param expiry the expiry time
	 * @param unit the expiry time unit
	 * @return the metadata holder
	 * @param <T> the metadata type
	 */
	@NotNull
	<T> MetadataHolder<T> get(final @NotNull String key,
							  final @NotNull MetadataType<T> type,
							  final @Range(from = 1, to = Long.MAX_VALUE) int expiry,
							  final @NotNull TimeUnit unit);

	/**
	 * Get a metadata holder for the specified
	 * metadata type
	 * @param key the metadata key
	 * @param type the metadata type
	 * @return the metadata holder
	 * @param <T> the metadata type
	 */
	@NotNull
	<T> Optional<MetadataHolder<T>> get(final @NotNull String key, final @NotNull MetadataType<T> type);

	/**
	 * Clear all the metadata
	 */
	void clear();
}
