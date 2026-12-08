package com.github.karmadeb.locklogin.neo.common.command.sender;

import com.github.karmadeb.locklogin.neo.api.security.authentication.AuthSession;
import com.github.karmadeb.locklogin.neo.api.user.account.Account;
import net.kyori.adventure.audience.Audience;
import org.jetbrains.annotations.ApiStatus.Internal;
import org.jetbrains.annotations.Contract;

import java.util.Objects;
import java.util.UUID;

/**
 * Platform-agnostic command sender
 */
@Internal
public class AgnosticPlayerSender extends AgnosticCommandSender {

	private final AuthSession<?> session;
	private final Account account;

	@Contract("null, _, _, _ -> fail; _, null, _, _ -> fail; _, _, null, _ -> fail; _, _, _, null -> fail")
	public AgnosticPlayerSender(final UUID uuid,
								final Audience audience,
								final AuthSession<?> session,
								final Account account) {
		super(uuid, audience);
		this.session = Objects.requireNonNull(session);
		this.account = Objects.requireNonNull(account);
	}

	public AuthSession<?> session() {
		return this.session;
	}

	public Account account() {
		return this.account;
	}
}