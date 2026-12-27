package com.github.karmadeb.locklogin.neo.common.bukkit.command;

import com.github.karmadeb.locklogin.neo.api.LockLogin;
import com.github.karmadeb.locklogin.neo.api.security.authentication.AuthSession;
import com.github.karmadeb.locklogin.neo.common.command.CommandManager;
import com.github.karmadeb.locklogin.neo.common.command.runner.CommandRunner;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandMap;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class RuntimeCommandManager extends CommandManager<Command> {

	private static final LockLogin<Player> api = LockLogin.get();

	/**
	 * Register a command
	 *
	 * @param runner      the command runner
	 * @param description the command description
	 * @return the registered command
	 */
	@Override
	public @NonNull Optional<Command> register(final @NotNull CommandRunner runner, final @NotNull String description) {
		api.platform().logger().info(String.format("Registering command %s", runner.label()));
		Objects.requireNonNull(runner);
		Objects.requireNonNull(description);

		if (CommandManager.register(runner)) {
			try {
				Field commandMap = Bukkit.getServer().getClass().getDeclaredField("commandMap");
				commandMap.setAccessible(true);

				CommandMap map = (CommandMap) commandMap.get(Bukkit.getServer());
				if (map.getCommand(runner.label()) != null) {
					api.platform().logger().info(String.format("Failed to register command %s. Command already exists",
							runner.label()));
					return Optional.empty();
				}

				BukkitCommandRunner command = new BukkitCommandRunner(runner, description);
				map.register("locklogin", command);
				command.register(map);

				try {
					Bukkit.getServer().getClass().getMethod("syncCommands").invoke(Bukkit.getServer());
				} catch (NoSuchMethodException ignored) {}

				api.platform().logger().info(String.format("Registered runtime command locklogin:%s",
						runner.label()));
				return Optional.of(command);
			} catch (ReflectiveOperationException ex) {
				api.platform().logger().error(String.format("Failed to register command %s into Bukkit platform",
						runner.label()), ex);
				return Optional.empty();
			}
		}

		return Optional.empty();
	}

	private static final class BukkitCommandRunner extends Command {

		private static final LockLogin<Player> api = LockLogin.get();
		private final CommandRunner runner;

		@Contract("null, _ -> fail; _, null -> fail")
		BukkitCommandRunner(final CommandRunner runner, final String description) {
			super(Objects.requireNonNull(runner).label());
			this.runner = runner;
			this.setDescription(Objects.requireNonNull(description));
		}

		/**
		 * Executes the command, returning its success
		 *
		 * @param sender       Source object which is executing this command
		 * @param commandLabel The alias of the command used
		 * @param args         All arguments passed to the command, split via ' '
		 * @return true if the command was successful, otherwise false
		 */
		@Override
		public boolean execute(final @NonNull CommandSender sender,
							   final @NonNull String commandLabel,
							   final @NonNull String[] args) {

			if (sender instanceof Player player) {
				AuthSession<Player> session = api.persistence().users().session(player);
				api.persistence().users().account(player).whenComplete((account, problem) -> {
					if (problem != null) {
						api.platform().logger().error(String.format("Failed to obtain account for %s",
								player.getName()), problem);
						return;
					}

					BukkitPlayerSender playerSender = new BukkitPlayerSender(player, session, account);
					CommandManager.execute(playerSender, commandLabel, List.of(args))
							.except(error ->
								api.platform().logger().error(String.format("Failed to execute command %s from %s",
										player.getName(), this.runner.label()), error));
				});
				return true;
			}

			BukkitSender genericSender = new BukkitSender(sender);
			CommandManager.execute(genericSender, commandLabel, List.of(args))
					.except(error ->
							api.platform().logger().error(String.format("Failed to execute command %s from %s",
									sender.getName(), this.runner.label()), error));

			return true;
		}
	}
}
