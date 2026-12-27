package com.github.karmadeb.locklogin.neo.common.command;

import com.github.karmadeb.locklogin.neo.api.LockLogin;
import com.github.karmadeb.locklogin.neo.api.agnostic.PlatformScheduler.Task;
import com.github.karmadeb.locklogin.neo.common.command.runner.CommandRunner;
import com.github.karmadeb.locklogin.neo.common.command.sender.AgnosticCommandSender;
import com.github.karmadeb.locklogin.neo.common.command.sender.AgnosticPlayerSender;
import com.github.karmadeb.locklogin.neo.common.i18n.keys.Keys;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.translation.Argument;
import org.jetbrains.annotations.ApiStatus.Internal;
import org.jetbrains.annotations.Contract;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;

/**
 * LockLogin NEO was developed with removing "magic platform-agnostic code",
 * but for internal usage, this behavior is still a requirement in order to speed
 * up development. The CommandRegistry allows to register platform-agnostic command
 * behavior to LockLogin
 */
@Internal
public final class CommandRegistry {

	private static final LockLogin<?> api = LockLogin.get();
	private static final Object lock = new Object();
	private static final Set<CommandRunner> COMMAND_RUNNERS = ConcurrentHashMap.newKeySet();

	private static final Map<UUID, CommandRunner> tasks = new ConcurrentHashMap<>();
	private static final Map<UUID, Object> clientLocks = new ConcurrentHashMap<>();

	/**
	 * Register a new command. If a command with the same
	 * label already exists, this method returns false
	 * @param command the command to register
	 * @return if the command was registered
	 */
	@Contract("null -> fail")
	static boolean register(final CommandRunner command) {
		Objects.requireNonNull(command);
		String cmdLabel = command.label();

		synchronized (lock) {
            if (COMMAND_RUNNERS.stream().anyMatch(c -> c.label().equalsIgnoreCase(cmdLabel))) {
                return false;
            }

            COMMAND_RUNNERS.add(command);
            return true;
		}
	}

	/**
	 * Execute the command
	 * @param sender the command sender
	 * @param label the command label
	 * @param args the command arguments
	 * @return the command executor
	 */
	@Contract("null, _, _ -> fail; _, null, _ -> fail; _, _, null -> fail")
	static Task<Void> execute(final AgnosticCommandSender sender, final String label, final List<String> args) {
		List<String> readonlyArgs = Collections.unmodifiableList(args);

		UUID id = sender.getUniqueId();
		Object lock = clientLocks.computeIfAbsent(id, _ -> new Object());

		synchronized (lock) {
			CommandRunner task = tasks.get(id);
			if (!sender.isServer() && task != null) {
				sender.sendMessage(Component.translatable(Keys.locklogin.internals.commands.busy,
						Argument.string("command", task.label())));
				return api.platform().scheduler().completed(null);
			}

			CommandRunner runner = COMMAND_RUNNERS.stream()
					.filter(c -> c.label().equalsIgnoreCase(label))
					.findFirst()
					.orElse(null);

			if (runner == null) {
				// We should not need to do that, as the platform-specific command manager only calls execute for
				// "known" commands. However, being too optimistic might end up in weird edge cases which is better
				// to simply just have covered
				sender.sendMessage(Component.translatable(Keys.locklogin.internals.commands.unknown,
						Argument.string("command", label)));
				return api.platform().scheduler().completed(null);
			}

			if (runner.playerOnly() && (sender.isServer() || !(sender instanceof AgnosticPlayerSender))) {
				sender.sendMessage(Component.translatable(Keys.locklogin.internals.commands.playeronly,
						Argument.string("command", label)));
				return api.platform().scheduler().completed(null);
			}

			tasks.put(id, runner);

			AtomicReference<Task<Void>> timeoutTask = new AtomicReference<>();
			Task<Void> main = api.platform().scheduler().runAsync(() -> {
				try {
					runner.apply(sender, readonlyArgs);
				} finally {
					tasks.remove(id);

					Task<Void> timeout;
					if ((timeout = timeoutTask.get()) != null) {
						timeout.cancel();
					}
				}
			});

			timeoutTask.set(api.platform().scheduler().runAsync(() -> {
				if (!main.closed()) {
					sender.sendMessage(Component.translatable(
							Keys.locklogin.internals.commands.timeout,
							Argument.string("command", label),
							Argument.numeric("time", 10)
					));

					tasks.remove(id);
				}
			}, 10, TimeUnit.SECONDS));

			return main;
		}
	}
}
