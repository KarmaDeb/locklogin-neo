package com.github.karmadeb.locklogin.neo.spigot;

import com.github.karmadeb.locklogin.neo.api.LockLogin.Stage;
import com.github.karmadeb.locklogin.neo.api.persistence.PersistenceManager;
import com.github.karmadeb.locklogin.neo.bukkit.BukkitLockLogin;
import com.github.karmadeb.locklogin.neo.bukkit.EssentialsLoader;
import com.github.karmadeb.locklogin.neo.bukkit.events.PlayerChatListener;
import com.github.karmadeb.locklogin.neo.bukkit.events.PlayerDangerEvent;
import com.github.karmadeb.locklogin.neo.bukkit.events.PlayerMoveListener;
import com.github.karmadeb.locklogin.neo.bukkit.events.PlayerRespawnListener;
import com.github.karmadeb.locklogin.neo.bukkit.limbo.LimboLocation;
import com.github.karmadeb.locklogin.neo.common.bootstrap.Bootstrap;
import com.github.karmadeb.locklogin.neo.common.bootstrap.BootstrapLoader;
import com.github.karmadeb.locklogin.neo.common.bootstrap.dependency.Dependency;
import com.github.karmadeb.locklogin.neo.common.bootstrap.dependency.manager.DependencyManager;
import com.github.karmadeb.locklogin.neo.common.bootstrap.dependency.manager.NeoDependencyManager;
import com.github.karmadeb.locklogin.neo.spigot.event.PlayerSpawnEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Set;
import java.util.concurrent.Executors;

public final class LockLoginPlugin implements Bootstrap {

	private final JavaPlugin plugin;
	private final BootstrapLoader bootstrapLoader;

	private final BukkitLockLogin api = new BukkitLockLogin("spigot");
	private final EssentialsLoader loader;
	private final SpigotDecisions decisions;

	public LockLoginPlugin(final JavaPlugin plugin, final BootstrapLoader loader) {
		this.plugin = plugin;
		this.bootstrapLoader = loader;

		api.registerAsProvider();
		this.loader = new EssentialsLoader(plugin);
		this.decisions = new SpigotDecisions(plugin);
	}

	@Override
	public void onLoad() {
		this.plugin.getLogger().info("Loading LockLogin dependencies, please wait...");
		try (DependencyManager manager = new NeoDependencyManager(this.plugin.getLogger(),
				this.bootstrapLoader,
				Executors.newVirtualThreadPerTaskExecutor())) {
			manager.loadDependencies(Set.of(
					Dependency.JOOQ,
					Dependency.R2DBC,
					Dependency.REACTIVE_STREAMS,
					Dependency.SLF4J_API,
					Dependency.SLF4J_SIMPLE,
					Dependency.APACHE_COMMONS_VALIDATOR,
					Dependency.MYSQL_DRIVER,
					Dependency.MARIADB_DRIVER,
					Dependency.POSTGRESQL_DRIVER,
					Dependency.SQLITE_DRIVER,
					Dependency.HIKARI,
					Dependency.LIQUIBASE,
					Dependency.PICOCLI,
					Dependency.APACHE_COMMONS_IO,
					Dependency.APACHE_COMMONS_LANG3,
					Dependency.APACHE_COMMONS_COLLECTION4
			));
		} catch (Exception ex) {
			throw new RuntimeException(ex);
		}

		api.setStage(Stage.CONFIGURATION);
		loader.configure();
	}

	@Override
	public void onEnable() {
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

		loader.postSetup();
	}

	@Override
	public void onDisable() {
		HandlerList.unregisterAll(this.plugin);
	}
}
