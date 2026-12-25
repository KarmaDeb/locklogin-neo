package com.github.karmadeb.locklogin.neo.api.protocol.backup;

import com.github.karmadeb.locklogin.neo.api.protocol.backup.capable.BackedUp;
import org.jetbrains.annotations.ApiStatus.Experimental;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;

/**
 * Generic backups manager
 * @apiNote This API is currently not implemented and will most likely
 * not be implemented in a long run
 */
@Experimental
public interface Backups<T extends BackedUp> {

	/**
	 * Get the current backups page
	 * @return the page
	 */
	int page();

	/**
	 * Get the maximum page
	 * @return the maximum backup page
	 */
	int max();

	/**
	 * Get the amount of elements in the current page
	 * @return the elements in page amount
	 */
	int elements();

	/**
	 * Get the count of all the elements
	 * @return the elements count
	 */
	long count();

	/**
	 * Get if there is a next page
	 * @return if there are more pages
	 */
	default boolean hasNext() {
		return this.page() != this.max();
	}

	/**
	 * Get if there was a previous page
	 * @return if there were previous pages
	 */
	default boolean hasPrevious() {
		return this.page() > 0;
	}

	/**
	 * Get the next page (or the current one if no
	 * more pages)
	 * @return the next page
	 */
	CompletableFuture<Backups<T>> next();

	/**
	 * Get the previous page (or the current one if no
	 * previous page)
	 * @return the previous pages
	 */
	CompletableFuture<Backups<T>> previous();

	/**
	 * Skips directly to the specified page. If no page
	 * is present, the future is completed exceptionally
	 * @param page the page to skip to
	 * @return the page
	 */
	CompletableFuture<Backups<T>> goTo(final int page);

	/**
	 * Fetch all the elements in the current page.
	 * @return the page elements
	 */
	@NotNull
	Backup<T>[] fetch();
}
