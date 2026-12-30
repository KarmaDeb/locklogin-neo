package com.github.karmadeb.locklogin.neo.common.bukkit.bridge;

import com.github.karmadeb.locklogin.neo.api.LockLogin;
import com.github.karmadeb.locklogin.neo.api.agnostic.PlatformScheduler.Task;
import com.github.karmadeb.locklogin.neo.api.agnostic.ServerPlatform;
import com.github.karmadeb.locklogin.neo.api.player.PlayerAdapter;
import com.github.karmadeb.locklogin.neo.api.player.protocol.messaging.ActionbarMessage;
import com.github.karmadeb.locklogin.neo.api.player.protocol.messaging.TitleMessage;
import com.github.karmadeb.locklogin.neo.api.player.protocol.positioning.Position;
import com.github.karmadeb.locklogin.neo.api.player.protocol.positioning.Vec2d;
import com.github.karmadeb.locklogin.neo.api.player.protocol.positioning.Vec3d;
import com.github.karmadeb.locklogin.neo.api.player.protocol.positioning.WorldIdentifier;
import com.github.karmadeb.locklogin.neo.common.audience.AudiencePlatform;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import org.bukkit.*;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public final class BukkitPlayerAdapter implements PlayerAdapter {

	private final OfflinePlayer player;
	private Task<Void> timedActionbar;

	@Contract("null -> fail")
	public BukkitPlayerAdapter(final OfflinePlayer player) {
		this.player = Objects.requireNonNull(player);
	}

	/**
	 * Get the adapted type
	 *
	 * @return the adapted type
	 */
	@Override
	public @NotNull Class<?> adapter() {
		return Player.class;
	}

	/**
	 * Get the player name
	 *
	 * @return the player name
	 */
	@Override
	public @NotNull Optional<String> getName() {
		return Optional.ofNullable(this.player.getName());
	}

	/**
	 * Get the player unique ID
	 *
	 * @return the UUID of the player
	 */
	@Override
	public @NotNull Optional<UUID> getUniqueId() {
		return Optional.of(this.player.getUniqueId());
	}

	/**
	 * Get the player audience
	 *
	 * @return the audience
	 */
	@Override
	public @NotNull Audience audience() {
		return AudiencePlatform.<CommandSender>get().audience(this.player.getUniqueId());
	}

	/**
	 * Send a message to the player
	 *
	 * @param message the message to send
	 */
	@Override
	public void sendMessage(final @NotNull String message) {
		this.sendMessage(message, new String[0]);
	}

	/**
	 * Send a message to the player
	 *
	 * @param message  the message to send
	 * @param messages the additional messages to send, each
	 *                 one in a new line
	 */
	@Override
	public void sendMessage(final @NotNull String message, final @NotNull String... messages) {
		Player online = this.player.getPlayer();
		if (online == null) {
			return;
		}

		String[] combined = new String[messages.length + 1];
		System.arraycopy(messages, 0, combined, 1, messages.length);
		combined[0] = message;

		online.sendMessage(combined);
	}

	/**
	 * Send a title message
	 *
	 * @param message the message
	 */
	@Override
	public void sendMessage(final @NotNull TitleMessage message) {
		Player online = this.player.getPlayer();
		if (online == null) {
			return;
		}

		String title = message.title().orElse(null);
		String subtitle = message.subtitle().orElse(null);

		online.sendTitle(title, subtitle, message.fadeIn(), message.show(), message.fadeOut());
	}

	/**
	 * Send an actionbar
	 *
	 * @param message the message
	 */
	@Override
	public void sendMessage(final @NotNull ActionbarMessage message) {
		Player online = this.player.getPlayer();
		if (online == null) {
			return;
		}

		if (this.timedActionbar != null) {
			this.timedActionbar.cancel();
		}

		AtomicInteger iterations = new AtomicInteger(Math.max(1, Math.max(20, message.time()) / 60));
		this.timedActionbar = ServerPlatform.get().scheduler().scheduleAsync(task -> {
			if (!this.player.isOnline()) {
				task.cancel();
				return;
			}

			if (iterations.decrementAndGet() == 0) {
				task.cancel();
			}

			this.audience().sendActionBar(Component.text(message.content().orElse("")));
		}, 1, TimeUnit.SECONDS);
	}

	/**
	 * Disconnect a client. If no reason is provided, the
	 * operation will not be performed
	 *
	 * @param reason the disconnect reason
	 */
	@Override
	public void disconnect(final @NotNull String reason) {
		if (this.timedActionbar != null) {
			this.timedActionbar.cancel();
		}

		Player online = this.player.getPlayer();
		if (online == null) {
			return;
		}

		online.kickPlayer(ChatColor.translateAlternateColorCodes('&', reason));
	}

	/**
	 * Move the client
	 *
	 * @param world the target world
	 */
	@Override
	public void moveTo(final @NotNull WorldIdentifier world) {
		Player online = this.player.getPlayer();
		if (online == null || (world.name().isEmpty() && world.uid().isEmpty())) {
			return;
		}

		Location location = online.getLocation();
		Vec3d pos = Vec3d.of(location.getX(), location.getY(), location.getZ());
		Vec2d rot = Vec2d.of(location.getYaw(), location.getPitch());

		this.moveTo(Position.of(world, pos, rot));
	}

	/**
	 * Move the client
	 *
	 * @param world  the target world
	 * @param vector the vector
	 */
	@Override
	public void moveTo(final @NotNull WorldIdentifier world, final @NotNull Vec3d vector) {
		Player online = this.player.getPlayer();
		if (online == null || (world.name().isEmpty() && world.uid().isEmpty())) {
			return;
		}

		Location location = online.getLocation();
		Vec2d rot = Vec2d.of(location.getYaw(), location.getPitch());

		this.moveTo(Position.of(world, vector, rot));
	}

	/**
	 * Move the client
	 *
	 * @param vector the vector
	 */
	@Override
	public void moveTo(final @NotNull Vec3d vector) {
		Player online = this.player.getPlayer();
		if (online == null) {
			return;
		}

		Location location = online.getLocation().clone();
		location.setX(vector.x());
		location.setY(vector.y());
		location.setZ(vector.z());

		online.teleport(location, TeleportCause.PLUGIN);
	}

	/**
	 * Move the client
	 *
	 * @param vector the vector
	 * @param dir    the direction
	 */
	@Override
	public void moveTo(final @NotNull Vec3d vector, final @NotNull Vec2d dir) {
		Player online = this.player.getPlayer();
		if (online == null) {
			return;
		}

		Location location = online.getLocation().clone();
		location.setX(vector.x());
		location.setY(vector.y());
		location.setZ(vector.z());

		location.setYaw(dir.yaw());
		location.setPitch(dir.pitch());

		online.teleport(location, TeleportCause.PLUGIN);
	}

	/**
	 * Move the client
	 *
	 * @param position the new position
	 */
	@Override
	public void moveTo(final @NotNull Position position) {
		Player online = this.player.getPlayer();
		if (online == null) {
			return;
		}

		WorldIdentifier world = position.world();
		World bukkitWorld = world.name().map(Bukkit::getWorld)
				.or(() -> world.uid().map(Bukkit::getWorld))
				.orElse(null);
		if (bukkitWorld == null) {
			return;
		}

		Location current = online.getLocation().clone();
		current.setWorld(bukkitWorld);
		current.setX(position.pos().x());
		current.setY(position.pos().y());
		current.setZ(position.pos().z());

		current.setYaw(position.dir().yaw());
		current.setPitch(position.dir().pitch());

		online.teleport(current);
	}

	/**
	 * Get the underlying player around the player
	 * adapter.
	 *
	 * @return the underlying player
	 */
	@Override
	public @NotNull Optional<Object> getUnderlyingPlayer() {
		Player online = this.player.getPlayer();
		if (online != null) {
			return Optional.of(online);
		}

		return Optional.of(this.player);
	}
}
