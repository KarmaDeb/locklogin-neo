package com.github.karmadeb.locklogin.neo.api.agnostic;

import com.github.karmadeb.locklogin.neo.api.sneaky.*;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.Callable;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;

/**
 * The agnostic scheduler allows to schedule tasks
 * regardless of the active server platform
 */
public interface PlatformScheduler {

	/**
	 * Synchronize execution onto the main platform
	 * thread
	 * @param execution the execution to synchronize
	 */
	void synchronize(final Runnable execution);

	/**
	 * Execute an operation asynchronously which
	 * returns
	 * @param task the task to execute
	 * @param delay the task delay
	 * @param unit the delay time unit
	 * @return the task result
	 * @param <T> the result type
	 */
	@NotNull
	<T> Task<T> runAsync(final @NotNull SneakySupplier<T> task, final long delay, final TimeUnit unit);

	/**
	 * Run a task asynchronously
	 * @param task the task to run
	 * @param delay the task delay
	 * @param unit the delay time unit
	 */
	void runAsync(final @NotNull SneakyConsumer<Task<Void>> task, final long delay, final TimeUnit unit);

	/**
	 * Run a task asynchronously
	 * @param task the task to run
	 * @param delay the task delay
	 * @param unit the delay time unit
	 */
	default Task<Void> runAsync(final @NotNull SneakyRunnable task, final long delay, final TimeUnit unit) {
		return this.runAsync(() -> {
			task.run();
			return null;
		}, delay, unit);
	}

	/**
	 * Execute an operation asynchronously which
	 * returns
	 * @param task the task to execute
	 * @return the task result
	 * @param <T> the result type
	 */
	@NotNull
	default <T> Task<T> runAsync(final @NotNull SneakySupplier<T> task) {
		return this.runAsync(task, 0, TimeUnit.MILLISECONDS);
	}

	/**
	 * Run a task asynchronously
	 * @param task the task to run
	 */
	default Task<Void> runAsync(final @NotNull SneakyRunnable task) {
		return this.runAsync(() -> {
			task.run();
			return null;
		});
	}

	/**
	 * Run a task asynchronously
	 * @param task the task to run
	 */
	default void runAsync(final @NotNull SneakyConsumer<Task<Void>> task) {
		this.runAsync(task, 0, TimeUnit.MILLISECONDS);
	}

	/**
	 * Execute an operation synchronously which
	 * returns
	 * @param task the task to execute
	 * @param delay the task delay
	 * @param unit the delay time unit
	 * @return the task result
	 * @param <T> the result type
	 */
	@NotNull
	<T> Task<T> runSync(final @NotNull SneakySupplier<T> task, final long delay, final TimeUnit unit);

	/**
	 * Execute an operation synchronously which
	 * returns
	 * @param task the task to execute
	 * @param delay the task delay
	 * @param unit the delay time unit
	 */
	void runSync(final @NotNull SneakyConsumer<Task<Void>> task, final long delay, final TimeUnit unit);

	/**
	 * Run a task synchronously
	 * @param task the task to run
	 * @param delay the task delay
	 * @param unit the delay time unit
	 */
	default Task<Void> runSync(final @NotNull SneakyRunnable task, final long delay, final TimeUnit unit) {
		return this.runSync(() -> {
			task.run();
			return null;
		}, delay, unit);
	}

	/**
	 * Execute an operation synchronously which
	 * returns
	 * @param task the task to execute
	 * @return the task result
	 * @param <T> the result type
	 */
	@NotNull
	default <T> Task<T> runSync(final @NotNull SneakySupplier<T> task) {
		return this.runAsync(task, 0, TimeUnit.MILLISECONDS);
	}

	/**
	 * Run a task synchronously
	 * @param task the task to run
	 */
	default Task<Void> runSync(final @NotNull SneakyRunnable task) {
		return this.runSync(() -> {
			task.run();
			return null;
		});
	}

	/**
	 * Run a task synchronously
	 * @param task the task to run
	 */
	default void runSync(final @NotNull SneakyConsumer<Task<Void>> task) {
		this.runSync(task, 0, TimeUnit.MILLISECONDS);
	}

	/**
	 * Execute an operation asynchronously which
	 * returns
	 * @param task the task to execute
	 * @param delay the task delay
	 * @param interval the interval to repeat the task
	 * @param unit the delay and interval time unit
	 * @return the task result
	 * @param <T> the result type
	 */
	@NotNull
	<T> Task<T> scheduleAsync(final @NotNull SneakySupplier<T> task,
							  final long delay,
							  final long interval,
							  final @NotNull TimeUnit unit);

	/**
	 * Execute an operation asynchronously which
	 * returns
	 * @param task the task to execute
	 * @param delay the task delay
	 * @param interval the interval to repeat the task
	 * @param unit the delay and interval time unit
	 * @return the task result
	 * @param <T> the result type
	 */
	@NotNull
	<T> Task<T> scheduleAsync(final @NotNull SneakyConsumer<Task<T>> task,
							  final long delay,
							  final long interval,
							  final @NotNull TimeUnit unit);

	/**
	 * Run a task asynchronously
	 * @param task the task to run
	 * @param delay the task delay
	 * @param interval the interval to repeat the task
	 * @param unit the delay time unit
	 */
	default Task<Void> scheduleAsync(final @NotNull SneakyRunnable task,
									 final long delay,
									 final long interval,
									 final @NotNull TimeUnit unit) {
		return this.scheduleAsync(() -> {
			task.run();
			return null;
		}, delay, interval, unit);
	}

	/**
	 * Execute an operation asynchronously which
	 * returns
	 * @param task the task to execute
	 * @return the task result
	 * @param <T> the result type
	 */
	@NotNull
	default <T> Task<T> scheduleAsync(final @NotNull SneakySupplier<T> task, final long interval, final @NotNull TimeUnit unit) {
		return this.scheduleAsync(task, 0, interval, unit);
	}

	/**
	 * Execute an operation asynchronously which
	 * returns
	 * @param task the task to execute
	 * @return the task result
	 * @param <T> the result type
	 */
	@NotNull
	default <T> Task<T> scheduleAsync(final @NotNull SneakyConsumer<Task<T>> task, final long interval, final @NotNull TimeUnit unit) {
		return this.scheduleAsync(task, 0, interval, unit);
	}

	/**
	 * Run a task asynchronously
	 * @param task the task to run
	 */
	default Task<Void> scheduleAsync(final @NotNull SneakyRunnable task, final long interval, final @NotNull TimeUnit unit) {
		return this.scheduleAsync(() -> {
			task.run();
			return null;
		}, 0, interval, unit);
	}

	/**
	 * Execute an operation synchronously which
	 * returns
	 * @param task the task to execute
	 * @param delay the task delay
	 * @param interval the interval to repeat the task
	 * @param unit the delay and interval time unit
	 * @return the task result
	 * @param <T> the result type
	 */
	@NotNull
	<T> Task<T> scheduleSync(final @NotNull SneakySupplier<T> task,
							  final long delay,
							  final long interval,
							  final @NotNull TimeUnit unit);

	/**
	 * Execute an operation synchronously which
	 * returns
	 * @param task the task to execute
	 * @param delay the task delay
	 * @param interval the interval to repeat the task
	 * @param unit the delay and interval time unit
	 * @return the task result
	 * @param <T> the result type
	 */
	@NotNull
	<T> Task<T> scheduleSync(final @NotNull SneakyConsumer<Task<T>> task,
							 final long delay,
							 final long interval,
							 final @NotNull TimeUnit unit);

	/**
	 * Run a task synchronously
	 * @param task the task to run
	 * @param delay the task delay
	 * @param interval the interval to repeat the task
	 * @param unit the delay time unit
	 */
	default Task<Void> scheduleSync(final @NotNull SneakyRunnable task,
									 final long delay,
									 final long interval,
									 final @NotNull TimeUnit unit) {
		return this.scheduleSync(() -> {
			task.run();
			return null;
		}, delay, interval, unit);
	}

	/**
	 * Execute an operation synchronously which
	 * returns
	 * @param task the task to execute
	 * @return the task result
	 * @param <T> the result type
	 */
	@NotNull
	default <T> Task<T> scheduleSync(final @NotNull SneakySupplier<T> task, final long interval, final @NotNull TimeUnit unit) {
		return this.scheduleSync(task, 0, interval, unit);
	}

	/**
	 * Execute an operation synchronously which
	 * returns
	 * @param task the task to execute
	 * @return the task result
	 * @param <T> the result type
	 */
	@NotNull
	default <T> Task<T> scheduleSync(final @NotNull SneakyConsumer<Task<T>> task, final long interval, final @NotNull TimeUnit unit) {
		return this.scheduleSync(task, 0, interval, unit);
	}

	/**
	 * Run a task synchronously
	 * @param task the task to run
	 */
	default Task<Void> scheduleSync(final @NotNull SneakyRunnable task, final long interval, final @NotNull TimeUnit unit) {
		return this.scheduleSync(() -> {
			task.run();
			return null;
		}, 0, interval, unit);
	}

	/**
	 * Create a completed task
	 * @param value the task value
	 * @return the task
	 * @param <B> the task type
	 */
	<B> Task<B> completed(final B value);

	/**
	 * Create a failed task
	 * @param cause the fail cause
	 * @return the task
	 * @param <B> the task type
	 */
	<B> Task<B> failed(final Throwable cause);

	/**
	 * Interrupt all the running tasks
	 */
	void interrupt();

	/**
	 * Represents a scheduled task
	 * @param <T> the task return type
	 */
	interface Task<T> {

		/**
		 * Cancel the current task
		 */
		void cancel();

		/**
		 * Join the task in the current thread and
		 * wait for completion. For repeating tasks, this
		 * will only wait until the next value, but not for
		 * every iteration. If the next value is an exception
		 * it will be thrown in the current thread
		 * @return the completed value, null for void
		 * @throws CompletionException for any exception thrown rather
		 * than a value provided
		 */
		T join() throws CompletionException;

		/**
		 * Get if the task has been canceled
		 * @return if the task is canceled
		 */
		boolean cancelled();

		/**
		 * Get if the task has been closed. Cancelling
		 * a task also closes it, but closing it does not
		 * cancel it
		 * @return if the task has been closed
		 */
		boolean closed();

		/**
		 * Schedule an operation after the task
		 * has been completed
		 * @param operation the operation to perform
		 * @return the task instance
		 */
		Task<T> then(final @NotNull SneakyConsumer<T> operation);

		/**
		 * Schedule an operation after the task
		 * has been completed with an exception
		 * @param operation the operation to perform
		 * @return the task instance
		 */
		Task<T> except(final @NotNull SneakyConsumer<Throwable> operation);

		/**
		 * Schedule an operation after the task
		 * has been completed, regardless if it was
		 * successful or failed
		 * @param operation the operation to perform
		 * @return the task instance
		 */
		Task<T> always(final @NotNull SneakyBiConsumer<T, Throwable> operation);

		/**
		 * Compose the result of the task into a
		 * sub-task which uses the current result
		 * to create a new task. If this method fails,
		 * this method creates a failed task; propagating
		 * the exception
		 * @param operation the operation to execute
		 * @return the new task
		 * @param <B> the new task type
		 */
		<B> Task<B> compose(final @NotNull SneakyFunction<T, Task<B>> operation);

		/**
		 * Schedule an operation after the task
		 * has been completed
		 * @param operation the operation to perform
		 * @return the task instance
		 */
		default Task<T> then(final @NotNull Callable<Void> operation) {
			return this.then(_ -> operation.call());
		}

		/**
		 * Schedule an operation after the task
		 * has been completed with an exception
		 * @param operation the operation to perform
		 * @return the task instance
		 */
		default Task<T> except(final @NotNull Callable<Void> operation) {
			return this.except(_ -> operation.call());
		}

		/**
		 * Schedule an operation after the task
		 * has been completed, regardless if it was
		 * successful or failed
		 * @param operation the operation to perform
		 * @return the task instance
		 */
		default Task<T> always(final @NotNull Callable<Void> operation) {
			return this.always((_, _) -> operation.call());
		}
	}
}
