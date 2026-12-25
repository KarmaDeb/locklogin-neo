package com.github.karmadeb.locklogin.neo.bukkit.scheduler;

import com.github.karmadeb.locklogin.neo.api.agnostic.PlatformScheduler.Task;
import com.github.karmadeb.locklogin.neo.api.sneaky.SneakyBiConsumer;
import com.github.karmadeb.locklogin.neo.api.sneaky.SneakyConsumer;
import com.github.karmadeb.locklogin.neo.api.sneaky.SneakyFunction;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;

import java.io.Closeable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletionException;
import java.util.concurrent.atomic.AtomicReference;

public final class LockLoginTask<T> implements Task<T>, Closeable {

	private final Object lock = new Object();
	private final AtomicReference<Boolean> cancelled = new AtomicReference<>(false);
	private final AtomicReference<Boolean> closed = new AtomicReference<>(false);
	private final Deque<JoinWaiter<T>> joinQueue = new ArrayDeque<>();
	private final List<LockLoginTask<T>> dependents = new ArrayList<>();

	private BukkitTask task;
	private SneakyBiConsumer<T, Throwable> consumer;
	private Result<T> lastResult;

	public LockLoginTask() {}

	/**
	 * Bind the locklogin task into a bukkit
	 * task
	 * @param task the task to bind to
	 * @return the current task
	 */
	public LockLoginTask<T> bindTo(final BukkitTask task) {
		this.task = task;
		return this;
	}

	/**
	 * Supply a value into the task processing
	 * chain.
	 * @param value the value to supply
	 */
	public void supply(final T value) {
		this.accept(new Result<>(value, null));
	}

	/**
	 * Supply an exception into the task processing
	 * chain.
	 * @param exception the exception to supply
	 */
	public void supplyError(final Throwable exception) {
		this.accept(new Result<>(null, Objects.requireNonNull(exception)));
	}

	private void accept(final Result<T> result) {
		Result<T> propagated = result;
		List<LockLoginTask<T>> next;
		synchronized (lock) {
			if (this.cancelled() || this.closed()) {
				return;
			}

			if (this.consumer != null) {
				try {
					this.consumer.accept(result.result, result.exception);
				} catch (Exception ex) {
					if (result.exception != null && result.exception != ex) {
						ex.addSuppressed(result.exception);
					}
					propagated = new Result<>(null, ex);
				}
			}

			JoinWaiter<T> waiter = this.joinQueue.pollFirst();
			if (waiter != null) {
				waiter.result = propagated;
				this.lock.notifyAll();
			}
			this.lastResult = propagated;
			next = List.copyOf(this.dependents);
		}

		for (LockLoginTask<T> dependent : next) {
			dependent.accept(propagated);
		}
	}

	private void addDependent(final LockLoginTask<T> dependent) {
		synchronized (lock) {
			if (this.lastResult != null) {
				dependent.accept(this.lastResult);
			}
			this.dependents.add(dependent);
		}
	}

	private LockLoginTask<T> newDependent() {
		LockLoginTask<T> dependent = new LockLoginTask<>();
		dependent.task = this.task;
		return dependent;
	}

	/**
	 * Cancel the current task
	 */
	@Override
	public void cancel() {
		synchronized (lock) {
			if (this.cancelled.get()) {
				return;
			}

			this.closed.compareAndSet(false, true);
			this.cancelled.compareAndSet(false, true);
			if (this.task != null && !this.task.isCancelled()) {
				this.task.cancel();
			}
			this.lock.notifyAll();
		}
	}

	/**
	 * Join the task in the current thread and
	 * wait for completion. For repeating tasks, this
	 * will only wait until the next value, but not for
	 * every iteration. If the next value is an exception
	 * it will be thrown in the current thread
	 * @return the completed value, null for void
	 */
	@Override
	public T join() {
		Thread thread = Thread.currentThread();
		boolean interrupted = false;
		JoinWaiter<T> waiter = new JoinWaiter<>();

		try {
			Result<T> result;
			synchronized (lock) {
				if (this.cancelled() || this.closed()) {
					throw new CompletionException(new CancellationException());
				}

				this.joinQueue.addLast(waiter);
				while (waiter.result == null) {
					if (this.cancelled() || this.closed()) {
						this.joinQueue.remove(waiter);
						throw new CompletionException(new InterruptedException());
					}

					try {
						this.lock.wait();
					} catch (InterruptedException _) {
						interrupted = true;
					}
				}
				result = waiter.result;
			}

			if (result.exception != null) {
				throw new CompletionException(result.exception);
			}

			return result.result;
		} finally {
			if (interrupted) {
				thread.interrupt();
			}
		}
	}

	/**
	 * Get if the task has been canceled
	 *
	 * @return if the task is canceled
	 */
	@Override
	public boolean cancelled() {
		return (this.task != null && this.task.isCancelled()) || this.cancelled.get();
	}

	/**
	 * Get if the task has been closed. Cancelling
	 * a task also closes it, but closing it does not
	 * cancel it
	 *
	 * @return if the task has been closed
	 */
	@Override
	public boolean closed() {
		return this.closed.get();
	}

	/**
	 * Schedule an operation after the task
	 * has been completed
	 *
	 * @param operation the operation to perform
	 * @return the task instance
	 */
	@Override
	public Task<T> then(final @NotNull SneakyConsumer<T> operation) {
		Objects.requireNonNull(operation);
		LockLoginTask<T> dependent = this.newDependent();
		dependent.consumer = (value, exception) -> {
			if (exception == null) {
				operation.accept(value);
			}
		};
		this.addDependent(dependent);
		return dependent;
	}

	/**
	 * Schedule an operation after the task
	 * has been completed with an exception
	 *
	 * @param operation the operation to perform
	 * @return the task instance
	 */
	@Override
	public Task<T> except(final @NotNull SneakyConsumer<Throwable> operation) {
		Objects.requireNonNull(operation);
		LockLoginTask<T> dependent = this.newDependent();
		dependent.consumer = (_, exception) -> {
			if (exception != null) {
				operation.accept(exception);
			}
		};
		this.addDependent(dependent);
		return dependent;
	}

	/**
	 * Schedule an operation after the task
	 * has been completed, regardless if it was
	 * successful or failed
	 *
	 * @param operation the operation to perform
	 * @return the task instance
	 */
	@Override
	public Task<T> always(final @NotNull SneakyBiConsumer<T, Throwable> operation) {
		Objects.requireNonNull(operation);
		LockLoginTask<T> dependent = this.newDependent();
		dependent.consumer = operation;
		this.addDependent(dependent);
		return dependent;
	}

	/**
	 * Compose the result of the task into a
	 * sub-task which uses the current result
	 * to create a new task. If this method fails,
	 * this method creates a failed task; propagating
	 * the exception
	 *
	 * @param operation the operation to execute
	 * @return the new task
	 */
	@Override
	public <B> Task<B> compose(final @NotNull SneakyFunction<T, Task<B>> operation) {
		Objects.requireNonNull(operation);
		LockLoginTask<T> composition = this.newDependent();
		LockLoginTask<B> delegated = new LockLoginTask<>();
		delegated.task = this.task;
		composition.consumer = (value, exception) -> {
			if (exception != null) {
				delegated.supplyError(exception);
				return;
			}

			try {
				Task<B> sub = Objects.requireNonNull(operation.apply(value));
				sub.always((result, failure) -> {
					if (failure == null) {
						delegated.supply(result);
					} else {
						delegated.supplyError(failure);
					}
				});
			} catch (Exception ex) {
				delegated.supplyError(ex);
			}
		};
		this.addDependent(composition);
		return delegated;
	}

	/**
	 * Closes this stream and releases any system resources associated
	 * with it. If the stream is already closed then invoking this
	 * method has no effect.
	 *
	 * <p> As noted in {@link AutoCloseable#close()}, cases where the
	 * close may fail require careful attention. It is strongly advised
	 * to relinquish the underlying resources and to internally
	 * <em>mark</em> the {@code Closeable} as closed, prior to throwing
	 * the {@code IOException}.
	 */
	@Override
	public void close() {
		synchronized (this.lock) {
			this.closed.compareAndSet(false, true);
			this.lock.notifyAll();

			if (this.task != null && !this.task.isCancelled()) {
				this.task.cancel();
			}
		}
	}

	private record Result<A>(A result, Throwable exception) {}

	private static final class JoinWaiter<A> {

		private Result<A> result;
	}
}
