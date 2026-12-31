package com.github.karmadeb.locklogin.neo.bukkit;

import com.github.karmadeb.locklogin.neo.common.bootstrap.Bootstrap;
import com.github.karmadeb.locklogin.neo.common.bootstrap.BootstrapLoader;
import com.github.karmadeb.locklogin.neo.common.bootstrap.dependency.Dependency;
import com.github.karmadeb.locklogin.neo.common.bootstrap.dependency.manager.DependencyManager;
import com.github.karmadeb.locklogin.neo.common.bootstrap.dependency.manager.NeoDependencyManager;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.Executors;

public final class LockLoginBukkitBootstrapper extends JavaPlugin {

	private static final String JAR_NAME = "locklogin.bootstrap";
	private static final String BOOTSTRAP_CLASS = "com.github.karmadeb.locklogin.neo.spigot.LockLoginPlugin";

	private final BootstrapLoader loader;
	private Bootstrap plugin;

	public LockLoginBukkitBootstrapper() {
		this.loader = new BootstrapLoader(getClass().getClassLoader(), JAR_NAME);
	}

	@Override
	public void onLoad() {
		System.setProperty("org." + "jooq.no-logo", "true");
		System.setProperty("org." + "jooq.no-tips", "true");

		try (DependencyManager manager = new NeoDependencyManager(this.getLogger(), this.loader,
				Executors.newVirtualThreadPerTaskExecutor())) {
			manager.loadDependencies(Set.of(
					Dependency.BOUNCY_CASTLE_PROVIDER,
					Dependency.JOOQ,
					Dependency.R2DBC,
					Dependency.REACTIVE_STREAMS,
					Dependency.SLF4J_API,
					Dependency.SLF4J_SIMPLE,
					Dependency.DRIVER_MYSQL,
					Dependency.DRIVER_MARIADB,
					Dependency.DRIVER_POSTGRESQL,
					Dependency.DRIVER_SQLITE,
					Dependency.HIKARI,
					Dependency.LIQUIBASE,
					Dependency.PICOCLI,
					Dependency.APACHE_COMMONS_VALIDATOR,
					Dependency.APACHE_COMMONS_IO,
					Dependency.APACHE_COMMONS_LANG3,
					Dependency.APACHE_COMMONS_COLLECTION4,
					Dependency.OPTION,
					Dependency.ADVENTURE_KEY,
					Dependency.ADVENTURE_NBT,
					Dependency.ADVENTURE_API,
					Dependency.ADVENTURE_MINIMESSAGE,
					Dependency.ADVENTURE_SERIALIZER_LEGACY,
					Dependency.ADVENTURE_SERIALIZER_JSON,
					Dependency.ADVENTURE_SERIALIZER_GSON,
					Dependency.ADVENTURE_SERIALIZER_PLAIN,
					Dependency.ADVENTURE_SERIALIZER_JSON_LEGACY,
					Dependency.ADVENTURE_PLATFORM_API,
					Dependency.ADVENTURE_PLATFORM_FACET,
					Dependency.ADVENTURE_PLATFORM_BUKKIT,
					Dependency.ADVENTURE_PLATFORM_VIAVERSION
			));
		} catch (Exception ex) {
			throw new RuntimeException(ex);
		}

		this.plugin = loader.boot(BOOTSTRAP_CLASS, JavaPlugin.class, this);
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
