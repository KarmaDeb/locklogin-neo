package com.github.karmadeb.locklogin.neo.bukkit.scheduler;

import com.github.karmadeb.locklogin.neo.api.agnostic.PlatformScheduler.Task;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CompletionException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LockLoginTaskTest {

	@Test
	void thenRunsOnlyForSuccessfulResultsAndPreservesValue() throws InterruptedException {
		LockLoginTask<String> source = newTask();
		AtomicInteger invocations = new AtomicInteger();
		var dependent = source.then(_ -> invocations.incrementAndGet());
		JoinResult<String> joined = startJoin(dependent);

		source.supply("result");

		assertEquals("result", joined.get());
		assertEquals(1, invocations.get());

		LockLoginTask<String> failedSource = newTask();
		AtomicInteger failedInvocations = new AtomicInteger();
		var failedDependent = failedSource.then(_ -> failedInvocations.incrementAndGet());
		JoinResult<String> failedJoin = startJoin(failedDependent);
		IllegalStateException failure = new IllegalStateException("failed");
		failedSource.supplyError(failure);

		CompletionException thrown = assertThrows(CompletionException.class, failedJoin::get);
		assertSame(failure, thrown.getCause());
		assertEquals(0, failedInvocations.get());

		LockLoginTask<String> throwingSource = newTask();
		IllegalArgumentException operationFailure = new IllegalArgumentException("then failed");
		var throwingDependent = throwingSource.then(_ -> {
			throw operationFailure;
		});
		JoinResult<String> throwingJoin = startJoin(throwingDependent);
		throwingSource.supply("result");
		CompletionException operationThrown = assertThrows(CompletionException.class, throwingJoin::get);
		assertSame(operationFailure, operationThrown.getCause());
	}

	@Test
	void exceptRunsOnlyForFailuresAndPreservesTheOutcome() throws InterruptedException {
		LockLoginTask<String> successfulSource = newTask();
		AtomicInteger successfulInvocations = new AtomicInteger();
		var successfulDependent = successfulSource.except(_ -> successfulInvocations.incrementAndGet());
		JoinResult<String> successfulJoin = startJoin(successfulDependent);
		successfulSource.supply("result");

		assertEquals("result", successfulJoin.get());
		assertEquals(0, successfulInvocations.get());

		LockLoginTask<String> failedSource = newTask();
		IllegalStateException failure = new IllegalStateException("failed");
		AtomicReference<Throwable> handled = new AtomicReference<>();
		var failedDependent = failedSource.except(handled::set);
		JoinResult<String> failedJoin = startJoin(failedDependent);
		failedSource.supplyError(failure);

		CompletionException thrown = assertThrows(CompletionException.class, failedJoin::get);
		assertSame(failure, thrown.getCause());
		assertSame(failure, handled.get());
	}

	@Test
	void alwaysRunsForSuccessfulAndFailedResults() throws InterruptedException {
		LockLoginTask<String> successfulSource = newTask();
		AtomicReference<String> successfulValue = new AtomicReference<>();
		var successfulDependent = successfulSource.always((value, failure) -> successfulValue.set(value));
		JoinResult<String> successfulJoin = startJoin(successfulDependent);
		successfulSource.supply("result");

		assertEquals("result", successfulJoin.get());
		assertEquals("result", successfulValue.get());

		LockLoginTask<String> failedSource = newTask();
		IllegalStateException failure = new IllegalStateException("failed");
		AtomicReference<Throwable> failedValue = new AtomicReference<>();
		var failedDependent = failedSource.always((value, cause) -> failedValue.set(cause));
		JoinResult<String> failedJoin = startJoin(failedDependent);
		failedSource.supplyError(failure);

		CompletionException thrown = assertThrows(CompletionException.class, failedJoin::get);
		assertSame(failure, thrown.getCause());
		assertSame(failure, failedValue.get());
	}

	@Test
	void eachJoinConsumesOnlyItsOwnNextValueInFifoOrder() throws InterruptedException {
		LockLoginTask<String> source = newTask();
		source.supply("unclaimed");
		JoinResult<String> firstJoin = startJoin(source);
		JoinResult<String> secondJoin = startJoin(source);

		source.supply("first");
		assertEquals("first", firstJoin.get());
		assertTrue(secondJoin.isAlive());
		source.supply("second");
		assertEquals("second", secondJoin.get());
	}

	@Test
	void composeFlattensSubtaskAndPropagatesSourceAndOperationFailures() throws InterruptedException {
		LockLoginTask<String> source = newTask();
		LockLoginTask<Integer> completedSubtask = newTask();
		completedSubtask.supply(42);
		var composed = source.compose(_ -> completedSubtask);
		JoinResult<Integer> composedJoin = startJoin(composed);
		source.supply("input");
		assertEquals(42, composedJoin.get());

		LockLoginTask<String> failedSource = newTask();
		IllegalStateException sourceFailure = new IllegalStateException("source failed");
		var failedComposition = failedSource.compose(_ -> newTask());
		JoinResult<?> failedJoin = startJoin(failedComposition);
		failedSource.supplyError(sourceFailure);
		CompletionException sourceThrown = assertThrows(CompletionException.class, failedJoin::get);
		assertSame(sourceFailure, sourceThrown.getCause());

		LockLoginTask<String> subtaskSource = newTask();
		LockLoginTask<Integer> failedSubtask = newTask();
		IllegalStateException subtaskFailure = new IllegalStateException("subtask failed");
		failedSubtask.supplyError(subtaskFailure);
		var failedSubtaskComposition = subtaskSource.compose(_ -> failedSubtask);
		JoinResult<Integer> failedSubtaskJoin = startJoin(failedSubtaskComposition);
		subtaskSource.supply("input");
		CompletionException subtaskThrown = assertThrows(CompletionException.class, failedSubtaskJoin::get);
		assertSame(subtaskFailure, subtaskThrown.getCause());

		LockLoginTask<String> throwingSource = newTask();
		IllegalArgumentException operationFailure = new IllegalArgumentException("compose failed");
		var throwingComposition = throwingSource.compose(_ -> {
			throw operationFailure;
		});
		JoinResult<?> throwingJoin = startJoin(throwingComposition);
		throwingSource.supply("input");
		CompletionException operationThrown = assertThrows(CompletionException.class, throwingJoin::get);
		assertSame(operationFailure, operationThrown.getCause());
	}

	private static <T> LockLoginTask<T> newTask() {
		return new LockLoginTask<T>().bindTo(new DummyTask());
	}

	private static <T> JoinResult<T> startJoin(final Task<T> task) throws InterruptedException {
		JoinResult<T> result = new JoinResult<>(task);
		result.start();
		awaitWaiting(result.thread);
		return result;
	}

	private static void awaitWaiting(final Thread thread) throws InterruptedException {
		long timeout = System.nanoTime() + 1_000_000_000L;
		while (thread.isAlive() && thread.getState() != Thread.State.WAITING && System.nanoTime() < timeout) {
			Thread.sleep(1);
		}
		assertEquals(Thread.State.WAITING, thread.getState());
	}

	private static final class JoinResult<T> {

		private final AtomicReference<T> value = new AtomicReference<>();
		private final AtomicReference<Throwable> failure = new AtomicReference<>();
		private final Thread thread;

		private JoinResult(final Task<T> task) {
			this.thread = new Thread(() -> {
				try {
					this.value.set(task.join());
				} catch (Throwable ex) {
					this.failure.set(ex);
				}
			});
		}

		private void start() {
			this.thread.start();
		}

		private T get() throws InterruptedException {
			this.thread.join(1000);
			assertFalse(this.thread.isAlive());
			Throwable throwable = this.failure.get();
			if (throwable instanceof RuntimeException runtimeException) {
				throw runtimeException;
			} else if (throwable != null) {
				throw new CompletionException(throwable);
			}
			return this.value.get();
		}

		private boolean isAlive() {
			return this.thread.isAlive();
		}
	}

	private static final class DummyTask implements BukkitTask {

		private boolean cancelled;

		@Override
		public int getTaskId() {
			return 0;
		}

		@Override
		public Plugin getOwner() {
			return null;
		}

		@Override
		public boolean isSync() {
			return false;
		}

		@Override
		public boolean isCancelled() {
			return cancelled;
		}

		@Override
		public void cancel() {
			this.cancelled = true;
		}
	}
}