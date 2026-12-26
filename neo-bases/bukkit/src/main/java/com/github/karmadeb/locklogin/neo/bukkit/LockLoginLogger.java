package com.github.karmadeb.locklogin.neo.bukkit;

import com.github.karmadeb.locklogin.neo.api.agnostic.PlatformLogger;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.logging.Level;

public final class LockLoginLogger implements PlatformLogger {

	private final JavaPlugin plugin;

	@Contract("null -> fail")
	public LockLoginLogger(final JavaPlugin plugin) {
		this.plugin = Objects.requireNonNull(plugin);
	}

	/**
	 * Debug message, usually not visible
	 *
	 * @param message the debug message
	 */
	@Override
	public void debug(final @NotNull String message) {
		this.plugin.getLogger().log(Level.CONFIG, message);
	}

	/**
	 * Info message
	 *
	 * @param message the message
	 */
	@Override
	public void info(final @NotNull String message) {
    	this.plugin.getLogger().info(message);
	}

	/**
	 * Warning message
	 *
	 * @param message the message
	 */
	@Override
	public void warn(final @NotNull String message) {
		this.plugin.getLogger().warning(message);
	}

	/**
	 * Error message
	 *
	 * @param message the message
	 * @param cause   the exception
	 */
	@Override
	public void error(final @NotNull String message, final Throwable cause) {
		if (cause == null) {
			this.plugin.getLogger().severe(message);
			return;
		}

		this.plugin.getLogger().log(Level.SEVERE, cause, () -> message);
	}

	/**
	 * Critical message
	 *
	 * @param reason the reason message
	 */
	@Override
	public void critical(final @NotNull String reason) {
		this.plugin.getLogger().severe(reason);
	}
}
