package com.github.karmadeb.locklogin.neo.bukkit.scheduler;

import com.github.karmadeb.locklogin.neo.api.agnostic.PlatformScheduler;
import com.github.karmadeb.locklogin.neo.api.sneaky.SneakyConsumer;
import com.github.karmadeb.locklogin.neo.api.sneaky.SneakySupplier;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.Iterator;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public final class LockLoginScheduler implements PlatformScheduler {

	private final JavaPlugin plugin;
	private final Set<LockLoginTask<?>> tasks = ConcurrentHashMap.newKeySet();
	private final BukkitTask dummy;

	@Contract("null -> fail")
	public LockLoginScheduler(final JavaPlugin plugin) {
		this.plugin = Objects.requireNonNull(plugin);
		this.dummy = new BukkitTask() {
			@Override
			public int getTaskId() {
				return 0;
			}

			@Override
			public @NonNull Plugin getOwner() {
				return plugin;
			}

			@Override
			public boolean isSync() {
				return false;
			}

			@Override
			public boolean isCancelled() {
				return false;
			}

			@Override
			public void cancel() {}
		};
	}

	private long toTicksPart(final long time, final TimeUnit unit) {
		return unit.toMillis(time) / 50;
	}

	/**
	 * Synchronize execution onto the main platform
	 * thread
	 *
	 * @param execution the execution to synchronize
	 */
	@Override
	public void synchronize(final Runnable execution) {
		if (Bukkit.isPrimaryThread()) {
			execution.run();
			return;
		}

		Bukkit.getScheduler().runTask(plugin, execution);
	}

	/**
	 * Execute an operation asynchronously which
	 * returns
	 *
	 * @param task  the task to execute
	 * @param delay the task delay
	 * @param unit  the delay time unit
	 * @return the task result
	 */
	@Override
	public @NotNull <T> Task<T> runAsync(@NotNull SneakySupplier<T> task, long delay, TimeUnit unit) {
		LockLoginTask<T> lockTask = new LockLoginTask<>();
		BukkitTask bt = Bukkit.getScheduler().runTaskLaterAsynchronously(plugin, () -> {
			try {
				lockTask.supply(task.call());
			} catch (Exception ex) {
				lockTask.supplyError(ex);
			} finally {
				lockTask.close();
				this.tasks.remove(lockTask);
			}
		}, toTicksPart(delay, unit));

		lockTask.bindTo(bt);
		this.tasks.add(lockTask);

		return lockTask;
	}

	/**
	 * Run a task asynchronously
	 *
	 * @param task  the task to run
	 * @param delay the task delay
	 * @param unit  the delay time unit
	 */
	@Override
	public void runAsync(@NotNull SneakyConsumer<Task<Void>> task, long delay, TimeUnit unit) {
		LockLoginTask<Void> lockTask = new LockLoginTask<>();
		BukkitTask bt = Bukkit.getScheduler().runTaskLaterAsynchronously(plugin, () -> {
			try {
				task.accept(lockTask);
				lockTask.supply(null);
			} catch (Exception ex) {
				lockTask.supplyError(ex);
			} finally {
				lockTask.close();
				this.tasks.remove(lockTask);
			}
		}, toTicksPart(delay, unit));

		lockTask.bindTo(bt);
		this.tasks.add(lockTask);
	}

	/**
	 * Execute an operation synchronously which
	 * returns
	 *
	 * @param task  the task to execute
	 * @param delay the task delay
	 * @param unit  the delay time unit
	 * @return the task result
	 */
	@Override
	public @NotNull <T> Task<T> runSync(@NotNull SneakySupplier<T> task, long delay, TimeUnit unit) {
		LockLoginTask<T> lockTask = new LockLoginTask<>();
		BukkitTask bt = Bukkit.getScheduler().runTaskLater(plugin, () -> {
			try {
				lockTask.supply(task.call());
			} catch (Exception ex) {
				lockTask.supplyError(ex);
			} finally {
				lockTask.close();
				this.tasks.remove(lockTask);
			}
		}, toTicksPart(delay, unit));

		lockTask.bindTo(bt);
		this.tasks.add(lockTask);

		return lockTask;
	}

	/**
	 * Execute an operation synchronously which
	 * returns
	 *
	 * @param task  the task to execute
	 * @param delay the task delay
	 * @param unit  the delay time unit
	 */
	@Override
	public void runSync(@NotNull SneakyConsumer<Task<Void>> task, long delay, TimeUnit unit) {
		LockLoginTask<Void> lockTask = new LockLoginTask<>();

		BukkitTask bt = Bukkit.getScheduler().runTaskLater(plugin, () -> {
			try {
				task.accept(lockTask);
				lockTask.supply(null);
			} catch (Exception ex) {
				lockTask.supplyError(ex);
			} finally {
				lockTask.close();
				this.tasks.remove(lockTask);
			}
		}, toTicksPart(delay, unit));

		lockTask.bindTo(bt);
		this.tasks.add(lockTask);
	}

	/**
	 * Execute an operation asynchronously which
	 * returns
	 *
	 * @param task     the task to execute
	 * @param delay    the task delay
	 * @param interval the interval to repeat the task
	 * @param unit     the delay and interval time unit
	 * @return the task result
	 */
	@Override
	public @NotNull <T> Task<T> scheduleAsync(@NotNull SneakySupplier<T> task, long delay, long interval, @NotNull TimeUnit unit) {
		LockLoginTask<T> lockTask = new LockLoginTask<>();
		BukkitTask bt = Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, () -> {
			try {
				lockTask.supply(task.call());
			} catch (Exception ex) {
				lockTask.supplyError(ex);
			}
		}, toTicksPart(delay, unit), toTicksPart(interval, unit));

		lockTask.bindTo(bt);
		this.tasks.add(lockTask);
		return lockTask;
	}

	/**
	 * Execute an operation asynchronously which
	 * returns
	 *
	 * @param task     the task to execute
	 * @param delay    the task delay
	 * @param interval the interval to repeat the task
	 * @param unit     the delay and interval time unit
	 * @return the task result
	 */
	@Override
	public @NotNull <T> Task<T> scheduleAsync(@NotNull SneakyConsumer<Task<T>> task, long delay, long interval, @NotNull TimeUnit unit) {
		LockLoginTask<T> lockTask = new LockLoginTask<>();

		BukkitTask bt = Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, () -> {
			try {
				task.accept(lockTask);
				lockTask.supply(null);
			} catch (Exception ex) {
				lockTask.supplyError(ex);
			}
		}, toTicksPart(delay, unit), toTicksPart(interval, unit));

		lockTask.bindTo(bt);
		this.tasks.add(lockTask);
		return lockTask;
	}

	/**
	 * Execute an operation synchronously which
	 * returns
	 *
	 * @param task     the task to execute
	 * @param delay    the task delay
	 * @param interval the interval to repeat the task
	 * @param unit     the delay and interval time unit
	 * @return the task result
	 */
	@Override
	public @NotNull <T> Task<T> scheduleSync(@NotNull SneakySupplier<T> task, long delay, long interval, @NotNull TimeUnit unit) {
		LockLoginTask<T> lockTask = new LockLoginTask<>();
		BukkitTask bt = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
			try {
				lockTask.supply(task.call());
			} catch (Exception ex) {
				lockTask.supplyError(ex);
			}
		}, toTicksPart(delay, unit), toTicksPart(interval, unit));

		lockTask.bindTo(bt);
		this.tasks.add(lockTask);

		return lockTask;
	}

	/**
	 * Execute an operation synchronously which
	 * returns
	 *
	 * @param task     the task to execute
	 * @param delay    the task delay
	 * @param interval the interval to repeat the task
	 * @param unit     the delay and interval time unit
	 * @return the task result
	 */
	@Override
	public @NotNull <T> Task<T> scheduleSync(@NotNull SneakyConsumer<Task<T>> task, long delay, long interval, @NotNull TimeUnit unit) {
		LockLoginTask<T> lockTask = new LockLoginTask<>();

		BukkitTask bt = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
			try {
				task.accept(lockTask);
				lockTask.supply(null);
			} catch (Exception ex) {
				lockTask.supplyError(ex);
			}
		}, toTicksPart(delay, unit), toTicksPart(interval, unit));

		lockTask.bindTo(bt);
		this.tasks.add(lockTask);

		return lockTask;
	}

	/**
	 * Create a completed task
	 *
	 * @param value the task value
	 * @return the task
	 */
	@Override
	public <B> Task<B> completed(final B value) {
		LockLoginTask<B> task = new LockLoginTask<B>().bindTo(this.dummy);
		task.supply(value);
		return task;
	}

	/**
	 * Create a failed task
	 *
	 * @param cause the fail cause
	 * @return the task
	 */
	@Override
	public <B> Task<B> failed(final Throwable cause) {
		LockLoginTask<B> task = new LockLoginTask<B>().bindTo(this.dummy);
		task.supplyError(cause);
		return task;
	}

	/**
	 * Interrupt all the running tasks
	 */
	@Override
	public void interrupt() {
		Bukkit.getScheduler().cancelTasks(this.plugin);

		Iterator<LockLoginTask<?>> iterator = this.tasks.iterator();
		while (iterator.hasNext()) {
			try(var _ = iterator.next()) {
				iterator.remove();
			}
		}
	}
}
