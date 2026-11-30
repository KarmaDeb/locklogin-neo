package com.github.karmadeb.locklogin.neo.common.bootstrap;

import org.jetbrains.annotations.Contract;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.net.MalformedURLException;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;

public final class BootstrapLoader extends URLClassLoader {

	static {
		URLClassLoader.registerAsParallelCapable();
	}

	private final Path bootstrap;

	@Contract("null, _ -> fail; _, null -> fail")
	public BootstrapLoader(final ClassLoader loaderClassLoader, final String jarResourcePath) throws BootstrapException {
		super(new URL[]{deploy(loaderClassLoader, jarResourcePath)}, loaderClassLoader);

		try {
			this.bootstrap = Path.of(this.getURLs()[0].toURI());
		} catch (URISyntaxException ex) {
			throw new BootstrapException("Failed to locate bootstrap jar file", ex);
		}
	}

	@Contract("null -> fail")
	public void append(final File file) {
		try {
			this.append(Objects.requireNonNull(file).toURI().toURL());
		} catch (MalformedURLException ex) {
			throw new RuntimeException(ex);
		}
	}

	@Contract("null -> fail")
	public void append(final Path path) {
		try {
			this.append(Objects.requireNonNull(path).toUri().toURL());
		} catch (MalformedURLException ex) {
			throw new RuntimeException(ex);
		}
	}

	@Contract("null -> fail")
	public void append(final URL url) {
		super.addURL(Objects.requireNonNull(url));
	}

	@Contract("null, _, _ -> fail; _, null, _ -> fail; _, _, null -> fail")
	public <T> Bootstrap boot(final String bootstrapClass, final Class<T> loaderPluginType, final T loaderPlugin) throws BootstrapException {
		Objects.requireNonNull(bootstrapClass);
		Objects.requireNonNull(loaderPluginType);
		Objects.requireNonNull(loaderPlugin);

		Class<? extends Bootstrap> plugin;
		try {
			plugin = loadClass(bootstrapClass).asSubclass(Bootstrap.class);
		} catch (ReflectiveOperationException e) {
			throw new BootstrapException("Unable to load bootstrap class", e);
		}

		Constructor<? extends Bootstrap> constructor;
		try {
			constructor = plugin.getConstructor(loaderPluginType, BootstrapLoader.class);
		} catch (ReflectiveOperationException e) {
			throw new BootstrapException("Unable to get bootstrap constructor", e);
		}

		try {
			return constructor.newInstance(loaderPlugin, this);
		} catch (ReflectiveOperationException e) {
			throw new BootstrapException("Unable to create bootstrap plugin instance", e);
		}
	}

	public void deleteJarResource() {
		try {
			Files.deleteIfExists(this.bootstrap);
		} catch (Exception _) {}
	}

	private static URL deploy(ClassLoader loaderClassLoader, String jarResourcePath) throws BootstrapException {
		URL bootstrap = loaderClassLoader.getResource(jarResourcePath);
		if (bootstrap == null) {
			throw new BootstrapException("Could not locate bootstrap");
		}

		Path path;
		try {
			path = Files.createTempFile("locklogin-neo", ".bootstrap.jar");
		} catch (IOException e) {
			throw new BootstrapException("Unable to create a temporary file", e);
		}

		Runtime.getRuntime().addShutdownHook(new Thread(() -> {
			try {
				Files.deleteIfExists(path);
			} catch (IOException _) {}
		}));
		path.toFile().deleteOnExit();

		try (InputStream in = bootstrap.openStream()) {
			Files.copy(in, path, StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			throw new BootstrapException("Unable to copy bootstrap to temporary path", e);
		}

		try {
			return path.toUri().toURL();
		} catch (MalformedURLException e) {
			throw new BootstrapException("Unable to get URL from path", e);
		}
	}

	@Override
	protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
		synchronized (getClassLoadingLock(name)) {
			Class<?> clazz = findLoadedClass(name);
			if (clazz != null) {
				return clazz;
			}

			try {
				clazz = findClass(name);
			} catch (ClassNotFoundException e) {
				clazz = super.loadClass(name, false);
			}
			if (resolve) {
				resolveClass(clazz);
			}
			return clazz;
		}
	}
}
