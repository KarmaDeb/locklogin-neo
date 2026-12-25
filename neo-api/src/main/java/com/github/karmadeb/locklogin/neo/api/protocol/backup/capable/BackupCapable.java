package com.github.karmadeb.locklogin.neo.api.protocol.backup.capable;

import org.jetbrains.annotations.ApiStatus.Experimental;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;

/**
 * A backup capable object allows itself to be
 * "backed up"
 * @apiNote This API is currently not implemented and will most likely
 * not be implemented in a long run
 */
@Experimental
public interface BackupCapable<T extends BackedUp> {

	/**
	 * Create a backup of the element
	 * @return the element backup
	 */
	@NotNull
	CompletableFuture<T> backup();

	/**
	 * Restore from the specified element
	 * @param backedUp the backed up element
	 */
	CompletableFuture<Void> restoreFrom(final @NotNull T backedUp);
}
