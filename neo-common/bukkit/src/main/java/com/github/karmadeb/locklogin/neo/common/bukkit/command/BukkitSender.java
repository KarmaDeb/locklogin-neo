package com.github.karmadeb.locklogin.neo.common.bukkit.command;

import com.github.karmadeb.locklogin.neo.common.bukkit.audience.BukkitAudience;
import com.github.karmadeb.locklogin.neo.common.command.sender.AgnosticCommandSender;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.Contract;

import java.util.Objects;

public final class BukkitSender extends AgnosticCommandSender {

	private final CommandSender sender;

	/**
	 * Create a new platform-agnostic sender
	 *
	 * @param sender   the sender
	 */
	@Contract("null -> fail")
	public BukkitSender(final CommandSender sender) {
		super(Objects.requireNonNull(sender).getName(), BukkitAudience.get().audience(sender));
		this.sender = sender;
	}

	/**
	 * Get if the sender is currently a master
	 * admin (AKA: Operator) of the server
	 *
	 * @return if the sender is a master admin
	 */
	@Override
	public boolean isMasterAdmin() {
		return this.sender.isOp();
	}

	/**
	 * Get if the sender has the specified permission
	 *
	 * @param permission the permission to check for
	 * @return if the permission is present
	 */
	@Override
	public boolean hasPermission(final String permission) {
		return this.sender.hasPermission(permission);
	}
}
