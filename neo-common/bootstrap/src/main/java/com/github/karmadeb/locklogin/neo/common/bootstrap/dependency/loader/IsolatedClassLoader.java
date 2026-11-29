package com.github.karmadeb.locklogin.neo.common.bootstrap.dependency.loader;

import java.net.URL;
import java.net.URLClassLoader;

public class IsolatedClassLoader extends URLClassLoader {

	static {
		ClassLoader.registerAsParallelCapable();
	}

	public IsolatedClassLoader(URL[] urls) {
		super(urls, ClassLoader.getSystemClassLoader().getParent());
	}

}
