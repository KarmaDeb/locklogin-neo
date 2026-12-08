package com.github.karmadeb.locklogin.neo.common.command;

import com.github.karmadeb.locklogin.neo.common.command.sender.AgnosticCommandSender;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.translation.Argument;
import org.jetbrains.annotations.ApiStatus.Internal;
import org.jetbrains.annotations.Contract;

import java.util.List;
import java.util.Map;
import java.util.UUID;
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

	private static final Executor EXECUTOR = Executors.newSingleThreadExecutor();

	private final Map<UUID, CommandTask> tasks = new ConcurrentHashMap<>();
	private final Map<UUID, Object> clientLocks = new ConcurrentHashMap<>();

	/**
	 * Execute the command
	 * @param sender the command sender
	 * @param label the command label
	 * @param args the command arguments
	 * @return the command executor
	 */
	@Contract("null, _, _ -> fail; _, null, _ -> fail; _, _, null -> fail")
	public CompletableFuture<Void> execute(final AgnosticCommandSender sender,
										   final String label,
										   final List<String> args) {
		UUID id = sender.getUniqueId();
		Object lock = clientLocks.computeIfAbsent(id, _ -> new Object());

		synchronized (lock) {
			CommandTask task = tasks.get(id);
			if (!sender.isServer() && task != null) {
				sender.sendMessage(Component.translatable("locklogin.internals.busy",
						Argument.string("command", task.command())));
				return CompletableFuture.completedFuture(null);
			}

			AtomicReference<Thread> thread = new AtomicReference<>();

			CompletableFuture<Void> completable = new CompletableFuture<>();
			EXECUTOR.execute(() -> {
				thread.set(Thread.currentThread());

				try {
					// TODO: Execute command
				} catch (Throwable ex) {
					// TODO: Log exception
				} finally {
					thread.updateAndGet(_ -> {
						completable.complete(null);
						return null;
					});
				}
			});

			completable.completeOnTimeout(null, 10, TimeUnit.SECONDS);
			return completable.thenRun(() -> {
				tasks.remove(id);
				clientLocks.remove(id);

				if (thread.get() != null) {
					sender.sendMessage(Component.translatable("locklogin.internals.timeout",
							Argument.numeric("time", 10)));
				}
			});
		}
	}

	public void close(final UUID client) {
		CommandTask task = this.tasks.remove(client);
		if (task != null) {
			try {
				task.timeout().cancel(true);
			} catch (Throwable _) {}

			try {
				task.task().cancel(true);
			} catch (Throwable _) {}
		}

		this.clientLocks.remove(client);
	}
}
