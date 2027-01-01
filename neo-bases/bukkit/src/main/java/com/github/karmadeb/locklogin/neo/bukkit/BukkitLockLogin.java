package com.github.karmadeb.locklogin.neo.bukkit;

import com.github.karmadeb.locklogin.neo.api.LockLogin;
import com.github.karmadeb.locklogin.neo.api.NamespacedIdentity;
import com.github.karmadeb.locklogin.neo.api.agnostic.ServerPlatform;
import com.github.karmadeb.locklogin.neo.api.cache.CacheManager;
import com.github.karmadeb.locklogin.neo.api.persistence.PersistenceManager;
import com.github.karmadeb.locklogin.neo.api.persistence.driver.PersistenceDriver;
import com.github.karmadeb.locklogin.neo.api.protocol.LockLoginProtocol;
import com.github.karmadeb.locklogin.neo.bukkit.scheduler.LockLoginScheduler;
import com.github.karmadeb.locklogin.neo.common.NeoServerPlatform;
import com.github.karmadeb.locklogin.neo.common.config.registry.ConfigurationRegistry;
import com.github.karmadeb.locklogin.neo.common.i18n.LocalizationRegistry;
import com.github.karmadeb.locklogin.neo.common.security.NeoHashMethodManager;
import com.github.karmadeb.locklogin.neo.common.security.authentication.NeoAuthLayerManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

public final class BukkitLockLogin extends LockLogin<Player> {

	private final ServerPlatform platform;
	private final ConfigurationRegistry configs = new ConfigurationRegistry();
	private final LocalizationRegistry locales = new LocalizationRegistry();
	private final NeoHashMethodManager hashes = new NeoHashMethodManager();
	private final NeoAuthLayerManager layers = new NeoAuthLayerManager();
	private PersistenceManager<Player> persistence;
	private CacheManager cache;

	public BukkitLockLogin(final String platform, final JavaPlugin plugin) {
		this.platform = new NeoServerPlatform(
				NamespacedIdentity.create("bukkit", platform),
				Player.class,
				Bukkit.getServer().getWorldContainer().toPath().resolve("plugins", "LockLogin"),
				new LockLoginScheduler(plugin),
				new LockLoginLogger(plugin)
		);
	}

	/**
	 * Get the current platform
	 *
	 * @return the current server platform
	 */
	@Override
	public @NotNull ServerPlatform platform() {
		return this.platform;
	}

	/**
	 * Get the configuration registry
	 *
	 * @return the configuration registry
	 */
	@Override
	public @NotNull ConfigurationRegistry configurations() {
		return this.configs;
	}

	/**
	 * Get the localization registry
	 *
	 * @return the localization registry
	 */
	@Override
	public @NotNull LocalizationRegistry localizations() {
		return this.locales;
	}

	/**
	 * Get the current persistence manager
	 *
	 * @return the persistence manager
	 */
	@Override
	public @NotNull PersistenceManager<Player> persistence() {
		return this.persistence;
	}

	/**
	 * Get the current cache manager
	 *
	 * @return the cache manager
	 */
	@Override
	public @NotNull CacheManager cache() {
		return this.cache;
	}

	/**
	 * Get the current hash manager
	 *
	 * @return the hash manager
	 */
	@Override
	public @NotNull NeoHashMethodManager hashes() {
		return this.hashes;
	}

	/**
	 * Get the current auth layer manager
	 *
	 * @return the auth layer manager
	 */
	@Override
	public @NotNull NeoAuthLayerManager authLayers() {
		return this.layers;
	}

	/**
	 * Get the current LockLogin protocol
	 *
	 * @return the plugin protocol
	 */
	@Override
	public @NotNull LockLoginProtocol protocol() {
		throw new UnsupportedOperationException("LockLogin protocol does not exist yet!");
	}

	/**
	 * Set the current persistence manager. This operation
	 * fails if the current stage is not {@link Stage#DRIVERS} or
	 * {@link Stage#CONFIGURATION}, it can also fail if the underlying
	 * {@link PersistenceDriver} is {@link PersistenceDriver#connected()}.
	 * This is also why some drivers might choose to early return true
	 * on this method as soon as a connection is attempted
	 *
	 * @param persistence the persistence manager
	 */
	@Override
	public void persistence(final @NotNull PersistenceManager<Player> persistence) {
		if (persistence == null ||
				this.stage != Stage.DRIVERS ||
				(this.persistence != null && this.persistence.driver().connected())) {
			return;
		}

		this.persistence = persistence;
	}

	/**
	 * Set the current cache manager. This operation is always available,
	 * unlike {@link #persistence(PersistenceManager)}. However, setting it to
	 * null will be ignored
	 *
	 * @param cache the cache manager
	 */
	@Override
	public void cache(final @NotNull CacheManager cache) {
		if (cache == null) {
			return;
		}

		this.cache = cache;
	}

	public void setStage(final Stage stage) {
		super.stage(stage);
	}

	public void registerAsProvider() {
		super.register();
	}
}
