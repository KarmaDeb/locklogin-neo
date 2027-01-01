package com.github.karmadeb.locklogin.neo.api.user.metadata;

import com.github.karmadeb.locklogin.neo.api.security.authentication.AuthLayer.Hook;
import org.jetbrains.annotations.NotNull;

/**
 * The metadata type acts only as an indicator for
 * {@link Metadata} to know the type he must look for
 * @param <T> the store type
 */
@SuppressWarnings("unchecked")
public interface MetadataType<T> {

	/**
	 * Allows storing a byte
	 */
	MetadataType<Byte> BYTE = () -> new Class[]{
			Byte.class,
			Byte.TYPE
	};

	/**
	 * Allows storing an integer
	 */
	MetadataType<Integer> INTEGER = () -> new Class[]{
			Integer.class,
			Integer.TYPE
	};

	/**
	 * Allows storing a long
	 */
	MetadataType<Long> LONG = () -> new Class[]{
			Long.class,
			Long.TYPE
	};

	/**
	 * Allows storing a float
	 */
	MetadataType<Float> FLOAT = () -> new Class[]{
			Float.class,
			Float.TYPE
	};

	/**
	 * Allows storing a double
	 */
	MetadataType<Double> DOUBLE = () -> new Class[]{
			Double.class,
			Double.TYPE
	};

	/**
	 * Allows storing raw text
	 */
	MetadataType<String> TEXT = () -> new Class[]{String.class};

	/**
	 * Allows storing binary data
	 */
	MetadataType<byte[]> BINARY = () -> new Class[]{
			Byte[].class,
			byte[].class
	};

	/**
	 * Allows storing an authentication flow hook
	 */
	MetadataType<Hook> HOOK = () -> new Class[]{Hook.class};

	/**
	 * Get the types supported
	 * @return the types
	 */
	@NotNull
	Class<? super T>[] types();
}