package com.github.karmadeb.locklogin.neo.common.bootstrap.dependency.manager;

import com.github.karmadeb.locklogin.neo.api.LockLogin;
import com.github.karmadeb.locklogin.neo.common.bootstrap.BootstrapLoader;
import com.github.karmadeb.locklogin.neo.common.bootstrap.dependency.Dependency;
import com.github.karmadeb.locklogin.neo.common.bootstrap.dependency.DependencyRegistry;
import com.github.karmadeb.locklogin.neo.common.bootstrap.dependency.Repository;
import com.github.karmadeb.locklogin.neo.common.bootstrap.dependency.exception.DownloadException;
import com.github.karmadeb.locklogin.neo.common.bootstrap.dependency.loader.IsolatedClassLoader;
import com.github.karmadeb.locklogin.neo.common.bootstrap.relocation.Relocation;
import com.github.karmadeb.locklogin.neo.common.bootstrap.relocation.Relocator;
import com.google.common.collect.ImmutableSet;

import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;

public final class NeoDependencyManager implements DependencyManager {

	private final DependencyRegistry registry;
	private final Path cacheDirectory;
	private final BootstrapLoader classPathAppender;
	private final Executor loadingExecutor;
	private final Collection<Repository> repositories;

	private final Map<Dependency, Path> loaded = new HashMap<>();
	private final Map<ImmutableSet<Dependency>, IsolatedClassLoader> loaders = new HashMap<>();
	private Relocator relocationHandler = null;

	public NeoDependencyManager(final BootstrapLoader loader, final Executor executor) {
		this.registry = new DependencyRegistry();
		this.cacheDirectory = setupCacheDirectory();
		this.classPathAppender = loader;
		this.loadingExecutor = executor;
		this.repositories = Repository.REMOTE_MAVEN_REPOSITORIES;
	}

	private synchronized Relocator getRelocationHandler() {
		if (this.relocationHandler == null) {
			this.relocationHandler = new Relocator(this);
		}
		return this.relocationHandler;
	}

	@Override
	public ClassLoader obtainClassLoaderWith(final Set<Dependency> dependencies) {
		ImmutableSet<Dependency> set = ImmutableSet.copyOf(dependencies);

		for (Dependency dependency : dependencies) {
			if (!this.loaded.containsKey(dependency)) {
				throw new IllegalStateException("Dependency " + dependency + " is not loaded.");
			}
		}

		synchronized (this.loaders) {
			IsolatedClassLoader classLoader = this.loaders.get(set);
			if (classLoader != null) {
				return classLoader;
			}

			URL[] urls = set.stream()
					.map(this.loaded::get)
					.map(file -> {
						try {
							return file.toUri().toURL();
						} catch (MalformedURLException e) {
							throw new RuntimeException(e);
						}
					})
					.toArray(URL[]::new);

			classLoader = new IsolatedClassLoader(urls);
			this.loaders.put(set, classLoader);
			return classLoader;
		}
	}

	@SuppressWarnings("CallToPrintStackTrace")
	@Override
	public void loadDependencies(final Set<Dependency> dependencies) {
		CountDownLatch latch = new CountDownLatch(dependencies.size());

		for (Dependency dependency : dependencies) {
			if (this.loaded.containsKey(dependency)) {
				latch.countDown();
				continue;
			}

			this.loadingExecutor.execute(() -> {
				try {
					loadDependency(dependency);
				} catch (Throwable e) {
					new RuntimeException("Unable to load dependency " + dependency.name(), e).printStackTrace();
				} finally {
					latch.countDown();
				}
			});
		}

		try {
			latch.await();
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}

	private void loadDependency(Dependency dependency) throws Exception {
		if (this.loaded.containsKey(dependency)) {
			return;
		}

		Path file = remapDependency(dependency, downloadDependency(dependency));
		this.loaded.put(dependency, file);

		if (this.classPathAppender != null && this.registry.shouldAutoLoad(dependency)) {
			this.classPathAppender.append(file);
		}
	}

	private Path downloadDependency(Dependency dependency) throws DownloadException {
		Path file = this.cacheDirectory.resolve(dependency.fileName(null));
		if (Files.exists(file)) {
			return file;
		}

		DownloadException lastError = null;
		for (Repository repo : this.repositories) {
			try {
				repo.download(dependency, file);
				return file;
			} catch (DownloadException e) {
				lastError = e;
			}
		}

		throw Objects.requireNonNull(lastError);
	}

	private Path remapDependency(Dependency dependency, Path normalFile) throws Exception {
		List<Relocation> rules = new ArrayList<>(dependency.getRelocations());
		this.registry.applyRelocationSettings(dependency, rules);

		if (rules.isEmpty()) {
			return normalFile;
		}

		String remappedFileName = dependency.fileName(DependencyRegistry.isGsonRelocated() ? "remap" : "remapped");
		Path remappedFile = this.cacheDirectory.resolve(remappedFileName);

		if (Files.exists(remappedFile)) {
			return remappedFile;
		}

		getRelocationHandler().remap(normalFile, remappedFile, rules);
		return remappedFile;
	}

	private static Path setupCacheDirectory() {
		LockLogin<?> api = LockLogin.get();

		Path cacheDirectory = api.platform().directory().resolve("libs");
		try {
			Files.createDirectories(cacheDirectory);
		} catch (IOException e) {
			throw new RuntimeException("Unable to create libs directory", e);
		}

		return cacheDirectory;
	}

	@SuppressWarnings("CallToPrintStackTrace")
	@Override
	public void close() {
		IOException firstEx = null;

		for (IsolatedClassLoader loader : this.loaders.values()) {
			try {
				loader.close();
			} catch (IOException ex) {
				if (firstEx == null) {
					firstEx = ex;
				} else {
					firstEx.addSuppressed(ex);
				}
			}
		}

		if (firstEx != null) {
			firstEx.printStackTrace();
		}
	}
}
