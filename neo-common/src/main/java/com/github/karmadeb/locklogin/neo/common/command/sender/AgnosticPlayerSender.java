package com.github.karmadeb.locklogin.neo.common.command.sender;

import com.github.karmadeb.locklogin.neo.api.security.authentication.AuthSession;
import com.github.karmadeb.locklogin.neo.api.user.account.Account;
import com.github.karmadeb.locklogin.neo.api.user.metadata.Metadata;
import net.kyori.adventure.audience.Audience;
import org.jetbrains.annotations.ApiStatus.Internal;
import org.jetbrains.annotations.Contract;

import java.util.Objects;
import java.util.UUID;

/**
 * Platform-agnostic command sender
 */
@Internal
public abstract class AgnosticPlayerSender extends AgnosticCommandSender {

	private final Metadata metadata;
	private final AuthSession<?> session;
	private final Account account;

	/**
	 * Create a new platform-agnostic player sender
	 * @param uuid the player uuid
	 * @param name the player name
	 * @param audience the player audience
	 * @param session the player session
	 * @param account the player account
	 */
	@Contract("""
			null, _, _, _, _, _ -> fail;\
			_, null, _, _, _, _ -> fail;\
			_, _, null, _, _, _ -> fail;\
			_, _, _, null, _, _ -> fail;\
			_, _, _, _, null, _ -> fail;\
			_, _, _, _, _, null -> fail;
			""")
	public AgnosticPlayerSender(final UUID uuid,
								final String name,
								final Audience audience,
								final Metadata metadata,
								final AuthSession<?> session,
								final Account account) {
		super(uuid, name, audience);
		this.metadata = Objects.requireNonNull(metadata);
		this.session = Objects.requireNonNull(session);
		this.account = Objects.requireNonNull(account);
	}

	/**
	 * Get the player metadata
	 * @return the metadata
	 */
	public Metadata metadata() {
		return this.metadata;
	}

	/**
	 * Get the player session
	 * @return the session
	 */
	public AuthSession<?> session() {
		return this.session;
	}

	/**
	 * Get the player account
	 * @return the account
	 */
	public Account account() {
		return this.account;
	}

	/**
	 * Disconnect the sender from the server
	 * @param reason the disconnect reason
	 */
	public abstract void disconnect(final String reason);
}