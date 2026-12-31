package com.github.karmadeb.locklogin.neo.spigot.event;

import com.github.karmadeb.locklogin.neo.api.LockLogin;
import com.github.karmadeb.locklogin.neo.api.security.authentication.AuthSession;
import com.github.karmadeb.locklogin.neo.api.security.authentication.AuthSession.Stage;
import com.github.karmadeb.locklogin.neo.bukkit.limbo.LimboLocation;
import com.github.karmadeb.locklogin.neo.common.audience.AudienceLegacyPlatform;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.spigotmc.event.player.PlayerSpawnLocationEvent;

public final class PlayerSpawnEvent implements Listener {

	private final LockLogin<Player> api = LockLogin.get();
	private final JavaPlugin plugin;

	public PlayerSpawnEvent(final JavaPlugin plugin) {
		this.plugin = plugin;
	}

	@EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
	public void onJoin(PlayerJoinEvent event) {
		Player player = event.getPlayer();
		AuthSession<Player> session = api.persistence().users().session(player);

		if (!session.stage().equals(Stage.FINISHED)) {
			player.setGameMode(GameMode.SPECTATOR);
		}
	}

	@EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
	public void onSpawn(final PlayerSpawnLocationEvent event) {
		Player player = event.getPlayer();
		Location targetLocation = event.getSpawnLocation();

		LimboLocation location = new LimboLocation(plugin, player);
		event.setSpawnLocation(location.limbo());
		location.save(targetLocation);

		AuthSession<Player> session = api.persistence().users().session(player);
		session.then((rs, fail) -> {
			if (rs) {
				api.platform().scheduler().synchronize(() -> {
					location.restore();
					player.setNoDamageTicks(20 * 5);
				});

				return;
			}

			switch (fail.result()) {
				case KICK -> player.kickPlayer(
						AudienceLegacyPlatform.get().resolve(player, fail.reason())
				);
				case MESSAGE -> player.sendMessage(
						AudienceLegacyPlatform.get().resolve(player, fail.reason()));
			}
		});
	}
}
