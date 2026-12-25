package com.github.karmadeb.locklogin.neo.api.agnostic;

import org.jetbrains.annotations.NotNull;

/**
 * The agnostic logger allows to log messages
 * into server console regardless of its logger
 * implementation
 */
public interface PlatformLogger {

	/**
	 * Debug message, usually not visible
	 * @param message the debug message
	 */
	void debug(final @NotNull String message);

	/**
	 * Info message
	 * @param message the message
	 */
	void info(final @NotNull String message);

	/**
	 * Warning message
	 * @param message the message
	 */
	void warn(final @NotNull String message);

	/**
	 * Error message
	 * @param message the message
	 * @param cause the exception
	 */
	void error(final @NotNull String message, final Throwable cause);

	/**
	 * Critical message
	 * @param reason the reason message
	 */
	void critical(final @NotNull String reason);
}
