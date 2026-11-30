package com.github.karmadeb.locklogin.neo.common.bootstrap.dependency.manager;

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
import java.io.InputStream;
import java.net.MalformedURLException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;
import java.util.logging.Logger;

@SuppressWarnings("LoggingSimilarMessage")
public final class NeoDependencyManager implements DependencyManager {

	private final Logger logger;
	private final DependencyRegistry registry;
	private final Path cacheDirectory;
	private final BootstrapLoader classPathAppender;
	private final Executor loadingExecutor;
	private final Collection<Repository> repositories;

	private final Map<Dependency, Path> loaded = new HashMap<>();
	private final Map<ImmutableSet<Dependency>, IsolatedClassLoader> loaders = new HashMap<>();
	private Relocator relocationHandler = null;

	public NeoDependencyManager(final Logger logger, final BootstrapLoader loader, final Executor executor) {
		this.logger = logger;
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
				throw new IllegalStateException("Dependency " + dependency.getName() + " is not loaded.");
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

	@Override
	public void loadDependencies(final Set<Dependency> dependencies) {
		CountDownLatch latch = new CountDownLatch(dependencies.size());

		RuntimeException group = new RuntimeException("Failed to load some dependencies");
		for (Dependency dependency : dependencies) {
			logger.info(String.format("Loading dependency %s", dependency.getName()));

			if (this.loaded.containsKey(dependency)) {
				logger.info(String.format("Dependency %s loaded successfully", dependency.getName()));

				latch.countDown();
				continue;
			}

			this.loadingExecutor.execute(() -> {
				try {
					loadDependency(dependency);
					logger.info(String.format("Dependency %s loaded successfully", dependency.getName()));
				} catch (Throwable e) {
					group.addSuppressed(new RuntimeException("Unable to load dependency " + dependency.name(), e));
				} finally {
					latch.countDown();
				}
			});
		}

		try {
			latch.await();
			if (group.getSuppressed().length > 0) {
				throw group;
			}
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}

	private void loadDependency(Dependency dependency) throws Exception {
		if (this.loaded.containsKey(dependency)) {
			logger.info(String.format("Dependency %s loaded successfully", dependency.getName()));
			return;
		}

		Path file = remapDependency(dependency, downloadDependency(dependency));
		this.loaded.put(dependency, file);

		if (this.classPathAppender != null && this.registry.shouldAutoLoad(dependency)) {
			logger.info(String.format("Injecting %s into loader bootstrap", dependency.getName()));
			this.classPathAppender.append(file);
		}
	}

	private Path downloadDependency(Dependency dependency) throws DownloadException {
		Path file = this.cacheDirectory.resolve(dependency.fileName(null));
		if (Files.exists(file)) {
			byte[] checksum = dependency.checksum();
			try {
				byte[] calculated = this.calculateSha1(file);
				if (MessageDigest.isEqual(checksum, calculated)) {
					return file;
				}
			} catch (Exception e) {
				throw new RuntimeException(e);
			}
		}

		logger.info(String.format("Dependency %s not found locally or is outdated. Downloading",
				dependency.getName()));
		DownloadException lastError = null;
		for (Repository repo : this.repositories) {
			try {
				repo.download(dependency, file);
				logger.info(String.format("Dependency %s was downloaded successfully from \"%s\"", dependency.getName(),
						repo.name().toLowerCase().replace("_", " ")));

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

		logger.info(String.format("Dependency %s remapped successfully", dependency.getName()));
		getRelocationHandler().remap(normalFile, remappedFile, rules);
		return remappedFile;
	}

	private static Path setupCacheDirectory() {
		Path cacheDirectory = Path.of("plugins", "LockLogin", "libs");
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

	private byte[] calculateSha1(final Path file) throws Exception {
		MessageDigest digest = MessageDigest.getInstance("SHA-1");
		try (InputStream reader = Files.newInputStream(file)) {
			byte[] buffer = new byte[4096];
			int read;
			while ((read = reader.read(buffer, 0, buffer.length)) != -1) {
				digest.update(buffer, 0, read);
			}
		}

		return digest.digest();
	}
}
