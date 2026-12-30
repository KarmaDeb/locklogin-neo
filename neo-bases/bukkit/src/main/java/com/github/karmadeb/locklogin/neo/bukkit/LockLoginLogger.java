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
	 * @param args    the message arguments
	 */
	@Override
	public void debug(final @NotNull String message, final Object... args) {
		this.plugin.getLogger().fine(processMessage(message, args));
	}

	/**
	 * Info message
	 *
	 * @param message the message
	 * @param args    the message arguments
	 */
	@Override
	public void info(final @NotNull String message, final Object... args) {
		this.plugin.getLogger().info(processMessage(message, args));
	}

	/**
	 * Warning message
	 *
	 * @param message the message
	 * @param args    the message arguments
	 */
	@Override
	public void warn(final @NotNull String message, final Object... args) {
		this.plugin.getLogger().warning(processMessage(message, args));
	}

	/**
	 * Error message
	 *
	 * @param message the message
	 * @param cause   the exception
	 * @param args    the message arguments
	 */
	@Override
	public void error(final @NotNull String message, final Throwable cause, final Object... args) {
		this.plugin.getLogger().log(Level.SEVERE, cause, () -> processMessage(message, args));
	}

	/**
	 * Critical message
	 *
	 * @param reason the reason message
	 * @param args   the message arguments
	 */
	@Override
	public void critical(final @NotNull String reason, final Object... args) {
		this.plugin.getLogger().severe(processMessage(reason, args));
	}

	static String processMessage(final String message, final Object... args) {
		final Object[] messageArgs = args == null ? new Object[0] : args;
		final StringBuilder builder = new StringBuilder(message.length());
		int argumentIndex = 0;

		for (int index = 0; index < message.length(); ) {
			final char current = message.charAt(index);

			if (current == '\\') {
				final int slashStart = index;
				while (index < message.length() && message.charAt(index) == '\\') {
					index++;
				}

				final int slashCount = index - slashStart;
				if (index + 1 < message.length()
						&& message.charAt(index) == '{'
						&& message.charAt(index + 1) == '}') {
					final boolean escaped = (slashCount & 1) == 1;
					final boolean hasArgument = argumentIndex < messageArgs.length;
					appendBackslashes(builder, escaped || hasArgument ? slashCount - 1 : slashCount);

					if (escaped || !hasArgument) {
						builder.append("{}");
					} else {
						builder.append(messageArgs[argumentIndex++]);
					}
					index += 2;
				} else {
					appendBackslashes(builder, slashCount);
				}
				continue;
			}

			if (current == '{' && index + 1 < message.length() && message.charAt(index + 1) == '{') {
				builder.append('{');
				index += 2;
			} else if (current == '}' && index + 1 < message.length() && message.charAt(index + 1) == '}') {
				builder.append('}');
				index += 2;
			} else if (current == '{' && index + 1 < message.length() && message.charAt(index + 1) == '}') {
				if (argumentIndex < messageArgs.length) {
					builder.append(messageArgs[argumentIndex++]);
				} else {
					builder.append("{}");
				}
				index += 2;
			} else {
				builder.append(current);
				index++;
			}
		}

		return builder.toString();
	}

	private static void appendBackslashes(final StringBuilder builder, final int count) {
		builder.repeat("\\", Math.max(0, count));
	}
}
