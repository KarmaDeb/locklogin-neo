package com.github.karmadeb.locklogin.neo.common.command.sender;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.ApiStatus.Internal;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.UUID;

/**
 * Platform-agnostic command sender
 */
@Internal
public class AgnosticCommandSender {

	public static final UUID SERVER_UUID = new UUID(0, 0);

	protected final UUID uuid;
	protected final Audience audience;

	@Contract("null -> fail")
	public AgnosticCommandSender(final Audience audience) {
		this(null, audience);
	}

	@Contract("_, null -> fail")
	public AgnosticCommandSender(final UUID uuid, final Audience audience) {
		this.uuid = Objects.requireNonNullElse(uuid, SERVER_UUID);
		this.audience = Objects.requireNonNull(audience);
	}

	public boolean isServer() {
		return this.uuid.equals(SERVER_UUID);
	}

	@NotNull
	public UUID getUniqueId() {
		return this.uuid;
	}

	@Contract("null -> fail")
	public void sendMessage(final Component component) {
		this.audience.sendMessage(Objects.requireNonNull(component));
	}
}
