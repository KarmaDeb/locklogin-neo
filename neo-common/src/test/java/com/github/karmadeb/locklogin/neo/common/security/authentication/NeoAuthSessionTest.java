package com.github.karmadeb.locklogin.neo.common.security.authentication;

import com.github.karmadeb.locklogin.neo.api.LockLogin;
import com.github.karmadeb.locklogin.neo.api.NamespacedIdentity;
import com.github.karmadeb.locklogin.neo.api.agnostic.PlatformLogger;
import com.github.karmadeb.locklogin.neo.api.agnostic.PlatformScheduler;
import com.github.karmadeb.locklogin.neo.api.agnostic.ServerPlatform;
import com.github.karmadeb.locklogin.neo.api.cache.CacheManager;
import com.github.karmadeb.locklogin.neo.api.configuration.registry.ConfigRegistry;
import com.github.karmadeb.locklogin.neo.api.i18n.registry.LocaleRegistry;
import com.github.karmadeb.locklogin.neo.api.persistence.PersistenceManager;
import com.github.karmadeb.locklogin.neo.api.protocol.LockLoginProtocol;
import com.github.karmadeb.locklogin.neo.api.security.HashManager;
import com.github.karmadeb.locklogin.neo.api.security.authentication.AuthLayer;
import com.github.karmadeb.locklogin.neo.api.security.authentication.AuthLayerManager;
import com.github.karmadeb.locklogin.neo.api.security.authentication.AuthSession;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

class NeoAuthSessionTest {

	private static final NeoAuthLayerManager LAYERS = new NeoAuthLayerManager();
	private static final NamespacedIdentity TAIL = NamespacedIdentity.create("test", "tail");

	@BeforeAll
	static void registerApi() {
		new TestLockLogin().registerInstance();
	}

	@Test
	void notifiesSubscribersAboutPipelineAndStageTransitions() throws Exception {
		List<AuthLayer.Hook> hooks = new ArrayList<>();
		List<AuthSession.StateSnapshot> snapshots = new ArrayList<>();
		NeoAuthSession<Object> session = new NeoAuthSession<>(Object.class);
		Object player = new Object();
		AuthLayer<Object> a = layer("subscriber-a", _ -> true, hooks, () -> {});
		AuthLayer<Object> b = layer("subscriber-b", _ -> true, hooks, () -> {});
		add(session, a);
		add(session, b);
		session.subscribe((client, snapshot) -> {
			assertSame(player, client);
			snapshots.add(snapshot);
		});

		session.start(player);
		session.stage(AuthSession.Stage.PROCESSING);
		session.stage(AuthSession.Stage.PENDING);
		hooks.getFirst().successful();
		hooks.get(1).successful();

		assertTrue(session.get());
		assertEquals(5, snapshots.size());
		for (AuthSession.StateSnapshot snapshot : snapshots) {
			assertNotNull(snapshot);
			assertNotNull(snapshot.from());
			assertNotNull(snapshot.to());
		}
		assertNull(snapshots.getFirst().from().layer());
		assertEquals(a.id(), snapshots.getFirst().to().layer().id());
		assertEquals(AuthSession.Stage.PROCESSING, snapshots.get(1).to().stage());
		assertEquals(AuthSession.Stage.PENDING, snapshots.get(2).to().stage());
		assertEquals(b.id(), snapshots.get(3).to().layer().id());
		assertNull(snapshots.getLast().to().layer());
		assertEquals(AuthSession.Stage.FINISHED, snapshots.getLast().to().stage());
	}

	@Test
	void stateSnapshotRejectsNullEndpointsButAllowsBoundaryLayers() {
		AuthSession.LayerStage boundary = new AuthSession.LayerStage(null, AuthSession.Stage.PENDING);

		assertNotNull(new AuthSession.StateSnapshot(boundary, boundary));
		assertThrows(NullPointerException.class,
				() -> new AuthSession.LayerStage(null, null));
		assertThrows(NullPointerException.class,
				() -> new AuthSession.StateSnapshot(null, boundary));
		assertThrows(NullPointerException.class,
				() -> new AuthSession.StateSnapshot(boundary, null));
	}

	@Test
	void notifiesSubscribersWhenSessionIsCancelled() {
		List<AuthLayer.Hook> hooks = new ArrayList<>();
		List<AuthSession.StateSnapshot> snapshots = new ArrayList<>();
		NeoAuthSession<Object> session = new NeoAuthSession<>(Object.class);
		add(session, layer("subscriber-cancel", _ -> true, hooks, () -> {}));
		session.subscribe((_, snapshot) -> snapshots.add(snapshot));

		session.start(new Object());

		assertTrue(session.cancel(false));
		assertNull(snapshots.getLast().to().layer());
		assertEquals(AuthSession.Stage.FINISHED, snapshots.getLast().to().stage());
	}

	@Test
	void retriesFailedLayerAfterFollowingChallengeSucceeds() throws Exception {
		List<String> events = new ArrayList<>();
		List<AuthLayer.Hook> hooks = new ArrayList<>();
		boolean[] completedDependency = {false};
		NeoAuthSession<Object> session = new NeoAuthSession<>(Object.class);

		AuthLayer<Object> a = layer("retry-a", _ -> completedDependency[0], hooks,
				() -> events.add("challenge-a"));
		AuthLayer<Object> b = layer("retry-b", _ -> true, hooks,
				() -> events.add("challenge-b"));
		AuthLayer<Object> c = layer("retry-c", _ -> true, hooks, () -> {
			events.add("challenge-c");
			completedDependency[0] = true;
		});
		add(session, a, () -> events.add("test-a"));
		add(session, b, () -> events.add("test-b"));
		add(session, c, () -> events.add("test-c"));

		session.start(new Object());
		completeChallenges(session, hooks);

		assertTrue(session.get());
		assertEquals(List.of("test-a", "test-b", "challenge-b", "test-a", "test-c", "challenge-c",
				"test-a", "challenge-a"), events);
		assertFalse(session.disabled(a.id()));
	}

	@Test
	void stopsAfterEveryLayerFailsItsTest() throws Exception {
		List<AuthLayer.Hook> hooks = new ArrayList<>();
		int[] tests = new int[2];
		NeoAuthSession<Object> session = new NeoAuthSession<>(Object.class);

		AuthLayer<Object> a = layer("always-a", _ -> {
			tests[0]++;
			return false;
		}, hooks, () -> fail("A failed its test and must not be challenged"));
		AuthLayer<Object> b = layer("always-b", _ -> {
			tests[1]++;
			return false;
		}, hooks, () -> fail("B failed its test and must not be challenged"));
		add(session, a);
		add(session, b);

		session.start(new Object());

		assertTrue(session.isDone());
		assertFalse(session.get());
		assertArrayEquals(new int[]{1, 1}, tests);
		assertTrue(hooks.isEmpty());
	}

	@Test
	void rechecksFailedLayersAfterLastUntestedLayerPassesItsTest() throws Exception {
		List<AuthLayer.Hook> hooks = new ArrayList<>();
		boolean[] dependencyCompleted = {false};
		int[] tests = new int[2];
		NeoAuthSession<Object> session = new NeoAuthSession<>(Object.class);

		AuthLayer<Object> a = layer("retry-after-last-a", _ -> {
			tests[0]++;
			return dependencyCompleted[0];
		}, hooks, () -> {});
		AuthLayer<Object> b = layer("retry-after-last-b", _ -> {
			tests[1]++;
			return dependencyCompleted[0];
		}, hooks, () -> {});
		AuthLayer<Object> c = layer("last-untested", _ -> true, hooks, () -> dependencyCompleted[0] = true);
		add(session, a);
		add(session, b);
		add(session, c);

		session.start(new Object());
		completeChallenges(session, hooks);

		assertTrue(session.get());
		assertArrayEquals(new int[]{2, 2}, tests);
	}

	@Test
	void finishesWithLastSuccessfulChallengeWhenSomeTestsAlwaysFail() throws Exception {
		List<AuthLayer.Hook> hooks = new ArrayList<>();
		int[] failedTests = new int[2];
		NeoAuthSession<Object> session = new NeoAuthSession<>(Object.class);

		AuthLayer<Object> a = layer("stuck-a", _ -> {
			failedTests[0]++;
			return false;
		}, hooks, () -> fail("A failed its test and must not be challenged"));
		AuthLayer<Object> b = layer("progress-b", _ -> true, hooks, () -> {});
		AuthLayer<Object> c = layer("stuck-c", _ -> {
			failedTests[1]++;
			return false;
		}, hooks, () -> fail("C failed its test and must not be challenged"));
		add(session, a);
		add(session, b);
		add(session, c);

		session.start(new Object());
		completeChallenges(session, hooks);

		assertTrue(session.get());
		assertArrayEquals(new int[]{2, 1}, failedTests);
	}

	private static AuthLayer<Object> layer(final String id,
											   final Predicate<Object> test,
											   final List<AuthLayer.Hook> hooks,
											   final Runnable challenge) {
		return new AuthLayer<>() {
			@Override
			public @NonNull NamespacedIdentity id() {
				return NamespacedIdentity.create("test", id);
			}

			@Override
			public @NonNull Class<Object> type() {
				return Object.class;
			}

			@Override
			public boolean autoRegister() {
				return false;
			}

			@Override
			public boolean test(final Object player) {
				return test.test(player);
			}

			@Override
			public @NonNull Hook challenge(final @NonNull Object player) {
				challenge.run();
				Hook hook = new Hook();
				hooks.add(hook);
				return hook;
			}
		};
	}

	private static void add(final NeoAuthSession<Object> session,
							final AuthLayer<Object> layer) {
		add(session, layer, () -> {});
	}

	private static void add(final NeoAuthSession<Object> session,
							final AuthLayer<Object> layer,
							final Runnable onTest) {
		AuthLayer<Object> tracked = new AuthLayer<>() {
			@Override
			public @NonNull NamespacedIdentity id() {
				return layer.id();
			}

			@Override
			public @NonNull Class<Object> type() {
				return layer.type();
			}

			@Override
			public boolean autoRegister() {
				return false;
			}

			@Override
			public boolean test(final Object player) {
				onTest.run();
				return layer.test(player);
			}

			@Override
			public @NonNull Hook challenge(final @NonNull Object player) {
				return layer.challenge(player);
			}
		};
		assertTrue(LAYERS.register(tracked));
		assertTrue(session.add(TAIL, tracked));
	}

	private static void completeChallenges(final NeoAuthSession<Object> session,
										   final List<AuthLayer.Hook> hooks) {
		for (int i = 0; i < hooks.size(); i++) {
			hooks.get(i).successful();
		}
		assertTrue(session.isDone());
	}

	private static final class TestLockLogin extends LockLogin<Object> {

		private final ServerPlatform platform = new ServerPlatform() {
			private final PlatformLogger logger = new PlatformLogger() {
				@Override
				public void debug(final String message, final Object... args) {}

				@Override
				public void info(final String message, final Object... args) {}

				@Override
				public void warn(final String message, final Object... args) {}

				@Override
				public void error(final String message, final Throwable cause, final Object... args) {}

				@Override
				public void critical(final String reason, final Object... args) {}
			};

			@Override
			public NamespacedIdentity id() {
				return NamespacedIdentity.create("test", "platform");
			}

			@Override
			public Class<?> provider() {
				return TestLockLogin.class;
			}

			@Override
			public Path directory() {
				return Path.of(".");
			}

			@Override
			public PlatformScheduler scheduler() {
				return null;
			}

			@Override
			public PlatformLogger logger() {
				return this.logger;
			}
		};

		private void registerInstance() {
			this.register();
		}

		@Override
		public @NonNull ServerPlatform platform() {
			return this.platform;
		}

		@Override
		public @NonNull ConfigRegistry configurations() {
			return null;
		}

		@Override
		public @NonNull LocaleRegistry localizations() {
			return null;
		}

		@Override
		public @NonNull PersistenceManager<Object> persistence() {
			return null;
		}

		/**
		 * Get the current cache manager
		 *
		 * @return the cache manager
		 */
		@Override
		public @NotNull CacheManager cache() {
			return null;
		}

		@Override
		public @NonNull HashManager hashes() {
			return null;
		}

		@Override
		public @NonNull AuthLayerManager authLayers() {
			return LAYERS;
		}

		@Override
		public @NonNull LockLoginProtocol protocol() {
			return null;
		}

		@Override
		public void persistence(final @NonNull PersistenceManager<Object> persistence) {}

		/**
		 * Set the current cache manager. This operation is always available,
		 * unlike {@link #persistence(PersistenceManager)}. However, setting it to
		 * null will be ignored
		 *
		 * @param cache the cache manager
		 */
		@Override
		public void cache(com.github.karmadeb.locklogin.neo.api.cache.@NotNull CacheManager cache) {

		}
	}
}