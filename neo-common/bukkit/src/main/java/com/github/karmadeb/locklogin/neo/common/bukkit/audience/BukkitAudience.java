package com.github.karmadeb.locklogin.neo.common.bukkit.audience;

import com.github.karmadeb.locklogin.neo.common.audience.AudiencePlatform;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.platform.bukkit.BukkitAudiences;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public final class BukkitAudience extends AudiencePlatform<CommandSender> {

	private final BukkitAudiences audiences;

	private BukkitAudience(final BukkitAudiences audiences) {
		this.audiences = audiences;
	}

	/**
	 * Get an audience
	 *
	 * @param sender the sender audience
	 * @return the audience
	 */
	@Override
	public @NotNull Audience audience(final CommandSender sender) {
		if (sender instanceof Player player) {
			return this.audiences.player(player);
		}

		return this.audiences.sender(sender);
	}

	/**
	 * Get an audience
	 *
	 * @param player the player audience
	 * @return the audience
	 */
	@Override
	public @NotNull Audience audience(UUID player) {
		return this.audiences.player(player);
	}

	public static void register(final BukkitAudiences audiences) {
		new BukkitAudience(audiences).register();
	}
}
