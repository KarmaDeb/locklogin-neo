package com.github.karmadeb.locklogin.neo.api.protocol.backup;

import com.github.karmadeb.locklogin.neo.api.protocol.backup.capable.BackedUp;
import org.jetbrains.annotations.ApiStatus.Experimental;
import org.jetbrains.annotations.NotNull;

import java.time.LocalDateTime;
import java.util.Iterator;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Represents a stored backup
 * @param <T> the backup object type
 * @apiNote This API is currently not implemented and will most likely
 * not be implemented in a long run
 */
@Experimental
public interface Backup<T extends BackedUp> extends Iterable<T> {

	/**
	 * Get the backup id
	 * @return the ID of the backup
	 */
	UUID id();

	/**
	 * Get the backup name. If no name was
	 * defined, this method returns an empty
	 * optional
	 * @return the backup name
	 */
	Optional<String> name();

	/**
	 * Set the backup name. This method fails
	 * when there is already a backup with the
	 * same name
	 * @param name the name of the backup
	 */
	CompletableFuture<Boolean> name(final String name);

	/**
	 * Get when the backup was created
	 * @return the backup creation date
	 */
	LocalDateTime createdAt();

	/**
	 * Get the backup size, this is not the amount of
	 * elements, but how many bytes in disk the backup
	 * uses. This is useful for calculating cloud usage
	 * quota
	 * @return the backup size
	 */
	int size();

	/**
	 * Get the backup hash. Useful for validating that the
	 * downloaded payload is not corrupted
	 * @return the payload hash
	 */
	byte @NotNull[] hash();

	/**
	 * Fetch the elements from the remote server. Please note
	 * this iterator is network bound, this means the backed up
	 * data is streamed, not directly downloaded, which also means
	 * a virtual thread should be used to iterate
	 * @return the element iterator
	 */
	@Override
	@NotNull Iterator<T> iterator();
}
