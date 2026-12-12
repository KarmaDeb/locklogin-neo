package com.github.karmadeb.locklogin.neo.common.command;

import com.github.karmadeb.locklogin.neo.api.agnostic.PlatformScheduler.Task;
import com.github.karmadeb.locklogin.neo.common.command.runner.CommandRunner;
import com.github.karmadeb.locklogin.neo.common.command.sender.AgnosticCommandSender;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;

/**
 * The command manager allows to dynamically install a
 * Bukkit command using a {@link CommandRunner} instance
 * @param <CT> the command type
 */
public abstract class CommandManager<CT> {

	private static CommandManager<?> instance;

	/**
	 * Register the current instance as the command
	 * manager
	 */
	public final void registerManager() {
		instance = this;
	}

	/**
	 * Register a command
	 * @param runner the command runner
	 * @param description the command description
	 * @return the registered command
	 */
	@NotNull
	public abstract Optional<CT> register(final @NotNull CommandRunner runner, final @NotNull String description);

	/**
	 * Execute the command
	 * @param sender the command sender
	 * @param label the command label
	 * @param args the command arguments
	 * @return the command executor
	 */
	@Contract("null, _, _ -> fail; _, null, _ -> fail; _, _, null -> fail")
	protected static Task<Void> execute(final AgnosticCommandSender sender,
										final String label,
										final List<String> args) {
		return CommandRegistry.execute(sender, label, args);
	}

	/**
	 * Register a new command. If a command with the same
	 * label already exists, this method returns false
	 * @param command the command to register
	 * @return if the command was registered
	 */
	@Contract("null -> fail")
	protected static boolean register(final CommandRunner command) {
		return CommandRegistry.register(command);
	}

	@SuppressWarnings("unchecked")
	public static <T> CommandManager<T> get() {
		return (CommandManager<T>) instance;
	}
}
