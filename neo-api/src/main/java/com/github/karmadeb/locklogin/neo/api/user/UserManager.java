package com.github.karmadeb.locklogin.neo.api.user;

import com.github.karmadeb.locklogin.neo.api.security.authentication.AuthSession;
import com.github.karmadeb.locklogin.neo.api.user.account.Account;
import com.github.karmadeb.locklogin.neo.api.user.metadata.Metadata;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * The user manager API allows to load accounts
 * and sessions of a player.
 * @param <T> the player type
 */
public interface UserManager<T> {

	/**
	 * Get a metadata instance for the specified player. The
	 * metadata lifetime is for the current client session, meaning
	 * if he disconnects, the metadata is completely cleared
	 * @param player the player to fetch metadata for
	 * @return the player metadata
	 */
	@NotNull
	Metadata metadata(final @NotNull T player);

	/**
	 * Get the existing session for the specified
	 * player. A player session can NEVER be missing as
	 * this method should server as a session factory too
	 * @param player the player
	 * @return the player session
	 */
	@NotNull
	AuthSession<T> session(final @NotNull T player);

	/**
	 * Get the existing account for the specified
	 * player. If the player never connected to the
	 * server this method creates a new account instance
	 * and returns it, implementations should use the
	 * player instance to fill the required fields.
	 * @param player the player
	 * @return the player account fetch task
	 */
	@NotNull
	CompletableFuture<? extends Account> account(final @NotNull T player);

	/**
	 * Get an existing account by its ID. If no record
	 * with ID is present, this method return an empty
	 * optional. The core difference between this and
	 * {@link #account(T)} is that this method does not
	 * create a new account instance as required.
	 * @param id the account id
	 * @return the player account fetch task
	 */
	@NotNull
	CompletableFuture<Optional<? extends Account>> account(final UUID id);

	/**
	 * Purge the user. This operation SHOULD NOT remove any
	 * persistent data, but clear the user session state and its
	 * metadata
	 * @param player the player to purge
	 */
	void purge(final T player);
}