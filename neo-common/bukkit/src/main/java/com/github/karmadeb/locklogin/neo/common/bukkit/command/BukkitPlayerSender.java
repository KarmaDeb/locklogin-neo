package com.github.karmadeb.locklogin.neo.common.bukkit.command;

import com.github.karmadeb.locklogin.neo.api.security.authentication.AuthSession;
import com.github.karmadeb.locklogin.neo.api.user.account.Account;
import com.github.karmadeb.locklogin.neo.common.bukkit.audience.BukkitAudience;
import com.github.karmadeb.locklogin.neo.common.command.sender.AgnosticPlayerSender;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Contract;

import java.util.Objects;

public final class BukkitPlayerSender extends AgnosticPlayerSender {

	private final Player player;

	/**
	 * Create a new platform-agnostic player sender
	 *
	 * @param player   the player
	 * @param session  the player session
	 * @param account  the player account
	 */
	@Contract("null, _, _ -> fail; _, null, _ -> fail; _, _, null -> fail")
	public BukkitPlayerSender(final Player player,
							  final AuthSession<?> session,
							  final Account account) {
		Objects.requireNonNull(player);
		Objects.requireNonNull(session);
		Objects.requireNonNull(account);

		super(player.getUniqueId(), player.getName(), BukkitAudience.get().audience(player), session, account);
		this.player = player;
	}

	/**
	 * Disconnect the sender from the server
	 *
	 * @param reason the disconnect reason
	 */
	@Override
	public void disconnect(final String reason) {
		this.player.kickPlayer(ChatColor.translateAlternateColorCodes('&', reason));
	}

	/**
	 * Get if the sender is currently a master
	 * admin (AKA: Operator) of the server
	 *
	 * @return if the sender is a master admin
	 */
	@Override
	public boolean isMasterAdmin() {
		return this.player.isOp();
	}

	/**
	 * Get if the sender has the specified permission
	 *
	 * @param permission the permission to check for
	 * @return if the permission is present
	 */
	@Override
	public boolean hasPermission(final String permission) {
		return this.player.hasPermission(permission);
	}
}