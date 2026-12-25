package com.github.karmadeb.locklogin.neo.bukkit;

import com.github.karmadeb.locklogin.neo.api.player.PlayerAdapterFactory;
import com.github.karmadeb.locklogin.neo.common.bootstrap.Bootstrap;
import com.github.karmadeb.locklogin.neo.common.bootstrap.BootstrapLoader;
import com.github.karmadeb.locklogin.neo.common.bootstrap.dependency.Dependency;
import com.github.karmadeb.locklogin.neo.common.bootstrap.dependency.manager.DependencyManager;
import com.github.karmadeb.locklogin.neo.common.bootstrap.dependency.manager.NeoDependencyManager;
import com.github.karmadeb.locklogin.neo.common.bukkit.bridge.BukkitPlayerAdapter;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.Executors;

public final class LockLoginBukkitBootstrapper extends JavaPlugin {

	private static final String JAR_NAME = "locklogin.bootstrap";
	private static final String BOOTSTRAP_CLASS = "com.github.karmadeb.locklogin.neo.spigot.LockLoginPlugin";

	private final BootstrapLoader loader;
	private final Bootstrap plugin;

	public LockLoginBukkitBootstrapper() {
		this.loader = new BootstrapLoader(getClass().getClassLoader(), JAR_NAME);
		this.plugin = loader.boot(BOOTSTRAP_CLASS, JavaPlugin.class, this);

		PlayerAdapterFactory.register(OfflinePlayer.class, BukkitPlayerAdapter::new);
	}

	@Override
	public void onLoad() {
		try (DependencyManager manager = new NeoDependencyManager(this.loader, Executors.newVirtualThreadPerTaskExecutor())) {
			manager.loadDependencies(Set.of(
					Dependency.BOUNCY_CASTLE_PROVIDER,
					Dependency.BOUNCY_CASTLE_TLS,
					Dependency.JOOQ,
					Dependency.R2DBC,
					Dependency.REACTIVE_STREAMS,
					Dependency.ADVENTURE_API,
					Dependency.ADVENTURE_PLATFORM_BUKKIT
			));
		} catch (Exception ex) {
			throw new RuntimeException(ex);
		}

		this.plugin.onLoad();
	}

	@Override
	public void onEnable() {
		Bukkit.getScheduler().scheduleSyncDelayedTask(this, this.plugin::onEnable);
	}

	@Override
	public void onDisable() {
		this.plugin.onDisable();

		try {
			this.loader.close();
			this.loader.deleteJarResource();
		} catch (IOException _) {}
	}
}
