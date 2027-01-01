package com.github.karmadeb.locklogin.neo.api.cache.container;

import org.jetbrains.annotations.NotNull;

import java.io.InputStream;
import java.io.OutputStream;

/**
 * The entry type allows serializing java types into
 * byte array which are supported by almost every
 * cache engine
 * @param <T> the java type
 */
public interface EntryType<T> {

	/**
	 * Parse the payload into a java object
	 * @param payload the payload
	 * @return the parsed java object
	 */
	@NotNull
	T toJava(final InputStream payload) throws Exception;

	/**
	 * Parse the java object into a payload
	 * @param obj the java object
	 * @return the serialized object
	 */
	@NotNull InputStream fromJava(final @NotNull T obj) throws Exception;
}
