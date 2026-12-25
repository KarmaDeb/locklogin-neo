package com.github.karmadeb.locklogin.neo.api.protocol.backup;

import com.github.karmadeb.locklogin.neo.api.protocol.backup.capable.BackedUp;
import org.jetbrains.annotations.ApiStatus.Experimental;
import org.jetbrains.annotations.NotNull;

import java.util.Iterator;
import java.util.concurrent.CompletableFuture;

/**
 * The protocol backup manager helps to work with how the
 * protocol backup system works
 * @apiNote This API is currently not implemented and will most likely
 * not be implemented in a long run
 */
@Experimental
public interface ProtocolBackupManager {

	/**
	 * Get or create a new store for the specified backed up
	 * element type. In LockLogin default protocol, only accounts
	 * are supported
	 * @param type the element type
	 * @return t
	 * @param <T> the backup element type
	 */
	@NotNull
	<T extends BackedUp> CompletableFuture<Backups<T>> get(final @NotNull Class<T> type);

	/**
	 * Creates a new backup. It's important to note this method will
	 * open an upload stream to the LockLogin protocol and stream data
	 * until the iterator is fully consumed.
	 * @param iterator the iterator to consume
	 * @return the created backup
	 * @param <T> the backup data type
	 */
	@NotNull
	<T extends BackedUp> CompletableFuture<Backup<T>> save(final @NotNull Iterator<T> iterator);

	/**
	 * Tries to remove a backup. If for any reason, the backup is
	 * not removed, this method returns false. In most cases this is
	 * because the backup does not exist, so it's worth checking
	 * @param backup the backup to remove
	 * @return the remove task
	 */
	@NotNull
	CompletableFuture<Boolean> remove(final Backup<?> backup);

	/**
	 * Get if a backup exists
	 * @param backup the backup to check for
	 * @return if the backup exists
	 */
	@NotNull
	CompletableFuture<Boolean> exists(final Backup<?> backup);
}
