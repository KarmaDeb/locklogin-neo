package com.github.karmadeb.locklogin.neo.common.command.sender;

import com.github.karmadeb.locklogin.neo.common.i18n.keys.Keys;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.minimessage.translation.Argument;
import org.jetbrains.annotations.ApiStatus.Internal;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.UUID;

/**
 * Platform-agnostic command sender
 */
@Internal
public abstract class AgnosticCommandSender {

	public static final UUID SERVER_UUID = new UUID(0, 0);

	protected final UUID uuid;
	protected final String name;
	protected final Audience audience;

	/**
	 * Create a new platform-agnostic sender
	 * @param name the sender name
	 * @param audience the sender audience
	 */
	@Contract("null, _ -> fail; _, null -> fail")
	public AgnosticCommandSender(final String name, final Audience audience) {
		this(null, name, audience);
	}

	/**
	 * Create a new platform-agnostic sender
	 * @param uuid the sender UUID
	 * @param name the sender name
	 * @param audience the sender audience
	 */
	@Contract("_, null, _ -> fail; _, _, null -> fail")
	public AgnosticCommandSender(final UUID uuid, final String name, final Audience audience) {
		this.uuid = Objects.requireNonNullElse(uuid, SERVER_UUID);
		this.name = Objects.requireNonNull(name);
		this.audience = Objects.requireNonNull(audience);
	}

	/**
	 * Get if the sender is currently the server
	 * instance. This includes but not limits to
	 * RCON command sender
	 * @return if the sender is server
	 */
	public boolean isServer() {
		return this.uuid.equals(SERVER_UUID);
	}

	/**
	 * Get the sender unique id.
	 * @return the UUID of the sender
	 */
	@NotNull
	public UUID getUniqueId() {
		return this.uuid;
	}

	/**
	 * Get the sender name
	 * @return the name of the sender
	 */
	@NotNull
	public String getName() {
		return this.name;
	}

	/**
	 * Send a message to the sender
	 * @param component the message component to send
	 */
	@Contract("null -> fail")
	public void sendMessage(final Component component) {
		this.audience.sendMessage(Component.join(
				JoinConfiguration.noSeparators(),
				Component.translatable(Keys.locklogin.internals.prefix),
				component
		));
	}

	/**
	 * Get if the sender is currently a master
	 * admin (AKA: Operator) of the server
	 * @return if the sender is a master admin
	 */
	public abstract boolean isMasterAdmin();

	/**
	 * Get if the sender has the specified permission
	 * @param permission the permission to check for
	 * @return if the permission is present
	 */
	public abstract boolean hasPermission(final String permission);
}
