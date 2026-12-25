package com.github.karmadeb.locklogin.neo.api.protocol;

import com.github.karmadeb.locklogin.neo.api.protocol.backup.ProtocolBackupManager;
import com.github.karmadeb.locklogin.neo.api.protocol.updater.VersionLog;
import org.jetbrains.annotations.ApiStatus.Experimental;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * The LockLogin protocol allows fetching and listening
 * for different events
 * @apiNote This API is currently not implemented and will most likely
 * not be implemented in a long run
 */
@Experimental
public interface LockLoginProtocol {

	/**
	 * Get the protocol active license
	 * @return the license
	 */
	@NotNull
	License license();

	/**
	 * Ensure a connection with the protocol. If the protocol is
	 * already connected, this method does nothing, even if the protocol
	 * is now disconnected (but it was). If the protocol was connected, but
	 * now it isn't, this method returns the "reconnect" task, which is not
	 * available publicly, but implementations should implement a real
	 * reconnect mechanism.
	 * @return the protocol connection task
	 */
	@NotNull
	CompletableFuture<Void> connect();

	/**
	 * Fetches the remote server to obtain all the released versions. This
	 * method should be called only once, and further calls to return the cached
	 * value. This is because LockLogin protocol notifies in live after a new
	 * update is released, as its underlying protocol is (by default) websockets
	 * @return the version log
	 */
	@NotNull
	CompletableFuture<VersionLog> updates();

	/**
	 * Get the protocol backup manager if the protocol allows so. This does not
	 * only require {@link License.Grant#BACKUP}, but also that the server confirms
	 * the current license has the grant, and the remote server supporting its logic.
	 * @return the protocol backup manager
	 */
	@NotNull
	Optional<ProtocolBackupManager> backups();
}
