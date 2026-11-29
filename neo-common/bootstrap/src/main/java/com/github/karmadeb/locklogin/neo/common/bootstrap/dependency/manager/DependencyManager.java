package com.github.karmadeb.locklogin.neo.common.bootstrap.dependency.manager;

import com.github.karmadeb.locklogin.neo.common.bootstrap.dependency.Dependency;

import java.util.Set;

public interface DependencyManager extends AutoCloseable {

	void loadDependencies(final Set<Dependency> dependencies);

	ClassLoader obtainClassLoaderWith(final Set<Dependency> dependencies);
}
