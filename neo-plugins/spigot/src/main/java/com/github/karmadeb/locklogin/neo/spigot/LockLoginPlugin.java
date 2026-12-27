package com.github.karmadeb.locklogin.neo.spigot;

import com.github.karmadeb.locklogin.neo.api.LockLogin.Stage;
import com.github.karmadeb.locklogin.neo.api.i18n.registry.LocaleDir;
import com.github.karmadeb.locklogin.neo.api.persistence.PersistenceManager;
import com.github.karmadeb.locklogin.neo.api.player.PlayerAdapterFactory;
import com.github.karmadeb.locklogin.neo.bukkit.BukkitLockLogin;
import com.github.karmadeb.locklogin.neo.bukkit.EssentialsLoader;
import com.github.karmadeb.locklogin.neo.bukkit.events.PlayerChatListener;
import com.github.karmadeb.locklogin.neo.bukkit.events.PlayerDangerEvent;
import com.github.karmadeb.locklogin.neo.bukkit.events.PlayerMoveListener;
import com.github.karmadeb.locklogin.neo.bukkit.events.PlayerRespawnListener;
import com.github.karmadeb.locklogin.neo.bukkit.limbo.LimboLocation;
import com.github.karmadeb.locklogin.neo.common.bootstrap.Bootstrap;
import com.github.karmadeb.locklogin.neo.common.bukkit.audience.BukkitAudience;
import com.github.karmadeb.locklogin.neo.common.bukkit.bridge.BukkitPlayerAdapter;
import com.github.karmadeb.locklogin.neo.common.bukkit.command.RuntimeCommandManager;
import com.github.karmadeb.locklogin.neo.common.i18n.system.SystemLocalization;
import com.github.karmadeb.locklogin.neo.spigot.event.PlayerSpawnEvent;
import net.kyori.adventure.platform.bukkit.BukkitAudiences;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Set;

public final class LockLoginPlugin implements Bootstrap {

	private final JavaPlugin plugin;
	private final BukkitLockLogin api;
	private final EssentialsLoader loader;
	private final SpigotDecisions decisions;

	private BukkitAudiences audience;

	public LockLoginPlugin(final JavaPlugin plugin) {
		this.api = new BukkitLockLogin("spigot", plugin);

		this.plugin = plugin;

		api.registerAsProvider();
		this.loader = new EssentialsLoader(plugin);
		this.decisions = new SpigotDecisions(plugin);

		PlayerAdapterFactory.register(OfflinePlayer.class, BukkitPlayerAdapter::new);
	}

	@Override
	public void onLoad() {
		new RuntimeCommandManager().registerManager();

		api.localizations().append(LocaleDir.MESSAGES, new SystemLocalization());
		api.setStage(Stage.CONFIGURATION);
		loader.configure();
	}

	@Override
	public void onEnable() {
		this.audience = BukkitAudiences.create(plugin);
		BukkitAudience.register(this.audience);

		LimboLocation.setup();

		api.configurations().configure().join();
		api.localizations().translate().join();

		api.setStage(Stage.DRIVERS);
		loader.setup();

		PersistenceManager<Player> persistence = api.persistence();
		// noinspection ConstantValue
		if (persistence == null) {
			Bukkit.getPluginManager().disablePlugin(this.plugin);
			return;
		}

		persistence.driver().connect().join();
		api.setStage(Stage.LOADED);

		PluginManager manager = Bukkit.getPluginManager();

		// TODO: Make this not a hardcoded set
		manager.registerEvents(new PlayerChatListener(Set.of("login", "register")), this.plugin);
		manager.registerEvents(new PlayerMoveListener(), this.plugin);
		manager.registerEvents(new PlayerDangerEvent(this.decisions), this.plugin);
		manager.registerEvents(new PlayerRespawnListener(), this.plugin);
		manager.registerEvents(new PlayerSpawnEvent(this.plugin), this.plugin);
	}

	@Override
	public void onDisable() {
		HandlerList.unregisterAll(this.plugin);
		if (this.audience != null) {
			this.audience.close();
		}
	}
}
