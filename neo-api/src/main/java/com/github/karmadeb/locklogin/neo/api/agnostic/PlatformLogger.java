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
	 * @param args the message arguments
	 */
	void debug(final @NotNull String message, final Object... args);

	/**
	 * Info message
	 * @param message the message
	 * @param args the message arguments
	 */
	void info(final @NotNull String message, final Object... args);

	/**
	 * Warning message
	 * @param message the message
	 * @param args the message arguments
	 */
	void warn(final @NotNull String message, final Object... args);

	/**
	 * Error message
	 * @param message the message
	 * @param cause the exception
	 * @param args the message arguments
	 */
	void error(final @NotNull String message, final Throwable cause, final Object... args);

	/**
	 * Critical message
	 * @param reason the reason message
	 * @param args the message arguments
	 */
	void critical(final @NotNull String reason, final Object... args);
}
