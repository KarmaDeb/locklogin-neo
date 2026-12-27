package com.github.karmadeb.locklogin.neo.api.security.hash;

import org.jetbrains.annotations.Contract;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * An object which can hold any primitive data
 * as part of metadata for a hash. This might be used
 * by some algorithms in order to provide information
 * when re-hashing. Please note, hash properties
 * are strict type bound, which means if you set
 * an int with key "A", getting a long with key "A"
 * will not return the int value, but instead return a
 * default value (0 if not provided)
 */
@SuppressWarnings("unused")
public final class HashProperties {

	private static final Map<Class<?>, Character> TYPE_MAPPINGS = Map.ofEntries(
			Map.entry(Boolean.TYPE, 'B'),
			Map.entry(Byte.TYPE, 'b'),
			Map.entry(Short.TYPE, 's'),
			Map.entry(Integer.TYPE, 'i'),
			Map.entry(Long.TYPE, 'l'),
			Map.entry(Float.TYPE, 'f'),
			Map.entry(Double.TYPE, 'd'),
			Map.entry(BigInteger.class, 'I'),
			Map.entry(BigDecimal.class, 'D'),
			Map.entry(Character.TYPE, 'c'),
			Map.entry(String.class, 'S')
	);

	private static final Map<Class<?>, Class<?>> PRIMITIVE_WRAPPERS = Map.of(
			Boolean.TYPE, Boolean.class,
			Byte.TYPE, Byte.class,
			Short.TYPE, Short.class,
			Integer.TYPE, Integer.class,
			Long.TYPE, Long.class,
			Float.TYPE, Float.class,
			Double.TYPE, Double.class,
			Character.TYPE, Character.class
	);

	private static class Value {
		private final Class<?> type;
		private final Object raw;

		public Value(final boolean value) {
			this(value, Boolean.TYPE);
		}

		public Value(final byte value) {
			this(value, Byte.TYPE);
		}

		public Value(final short value) {
			this(value, Short.TYPE);
		}

		public Value(final int value) {
			this(value, Integer.TYPE);
		}

		public Value(final long value) {
			this(value, Long.TYPE);
		}

		public Value(final float value) {
			this(value, Float.TYPE);
		}

		public Value(final double value) {
			this(value, Double.TYPE);
		}

		public Value(final BigInteger value) {
			this(value, BigInteger.class);
		}

		public Value(final BigDecimal value) {
			this(value, BigDecimal.class);
		}

		public Value(final char value) {
			this(value, Character.TYPE);
		}

		public Value(final String value) {
			this(value, String.class);
		}

		private Value(final Object obj, final Class<?> type) {
			this.raw = obj;
			this.type = type;
		}

		public Object get() {
			return this.raw;
		}

		public Class<?> type() {
			return this.type;
		}
	}

	private final SequencedMap<String, Value> values;

	public HashProperties() {
		this.values = new LinkedHashMap<>();
	}

	@Contract("null -> fail")
	public HashProperties(final HashProperties properties) {
		SequencedMap<String, Value> copy = new LinkedHashMap<>(Objects.requireNonNull(properties).values);
		this.values = Collections.unmodifiableSequencedMap(copy);
	}

	public void unset(final String key) {
		if (key == null) {
			return;
		}
		this.values.remove(key);
	}

	public void set(final String key, final boolean value) {
		if (key == null) return;
		this.values.put(key, new Value(value));
	}

	public void set(final String key, final byte value) {
		if (key == null) return;
		this.values.put(key, new Value(value));
	}

	public void set(final String key, final short value) {
		if (key == null) return;
		this.values.put(key, new Value(value));
	}

	public void set(final String key, final int value) {
		if (key == null) return;
		this.values.put(key, new Value(value));
	}

	public void set(final String key, final long value) {
		if (key == null) return;
		this.values.put(key, new Value(value));
	}

	public void set(final String key, final float value) {
		if (key == null) return;
		this.values.put(key, new Value(value));
	}

	public void set(final String key, final double value) {
		if (key == null) return;
		this.values.put(key, new Value(value));
	}

	public void set(final String key, final BigInteger value) {
		if (key == null || value == null) return;
		this.values.put(key, new Value(value));
	}

	public void set(final String key, final BigDecimal value) {
		if (key == null || value == null) return;
		this.values.put(key, new Value(value));
	}

	public void set(final String key, final char value) {
		if (key == null) return;
		this.values.put(key, new Value(value));
	}

	public void set(final String key, final String value) {
		if (key == null || value == null) return;
		this.values.put(key, new Value(value));
	}

	public boolean getBoolean(final String key) { return this.getBoolean(key, false); }
	public byte getByte(final String key) { return this.getByte(key, (byte) 0); }
	public short getShort(final String key) { return this.getShort(key, (short) 0); }
	public int getInt(final String key) { return this.getInt(key, 0); }
	public long getLong(final String key) { return this.getLong(key, 0L); }
	public float getFloat(final String key) { return this.getFloat(key, 0F); }
	public double getDouble(final String key) { return this.getDouble(key, 0D); }
	public BigInteger getBigInt(final String key) { return this.getBigInt(key, BigInteger.ZERO); }
	public BigDecimal getBigDecimal(final String key) { return this.getBigDecimal(key, BigDecimal.ZERO); }
	public char getChar(final String key) { return this.getChar(key, '\0'); }
	public String getString(final String key) { return this.getString(key, ""); }

	public boolean getBoolean(final String key, final boolean def) { return this.get(key, Boolean.TYPE, def); }
	public byte getByte(final String key, final byte def) { return this.get(key, Byte.TYPE, def); }
	public short getShort(final String key, final short def) { return this.get(key, Short.TYPE, def); }
	public int getInt(final String key, final int def) { return this.get(key, Integer.TYPE, def); }
	public long getLong(final String key, final long def) { return this.get(key, Long.TYPE, def); }
	public float getFloat(final String key, final float def) { return this.get(key, Float.TYPE, def); }
	public double getDouble(final String key, final double def) { return this.get(key, Double.TYPE, def); }
	public BigInteger getBigInt(final String key, final BigInteger def) { return this.get(key, BigInteger.class, def); }
	public BigDecimal getBigDecimal(final String key, final BigDecimal def) { return this.get(key, BigDecimal.class, def); }
	public char getChar(final String key, final char def) { return this.get(key, Character.TYPE, def); }
	public String getString(final String key, final String def) { return this.get(key, String.class, def); }

	@Override
	public String toString() {
		StringBuilder builder = new StringBuilder();

		for (Map.Entry<String, Value> entry : this.values.entrySet()) {
			String key = entry.getKey();
			Value value = entry.getValue();

			Character type = TYPE_MAPPINGS.get(value.type());
			if (type == null) {
				continue;
			}

			String raw = String.valueOf(value.get())
					.replace("\\", "\\\\")
					.replace("&", "\\&");

			builder.append(key)
					.append("=")
					.append(type)
					.append(raw)
					.append("&");
		}
		if (builder.isEmpty()) {
			return "";
		}

		return builder.substring(0, builder.length() - 1);
	}

	@SuppressWarnings("unchecked")
	private <T> T get(final String key, final Class<T> type, final T def) {
		if (key == null || type == null) {
			return def;
		}

		Value v = this.values.get(key);
		if (v == null || !v.type().equals(type)) {
			return def;
		}

		Object raw = v.get();
		if (raw == null) {
			return def;
		}

		Class<?> targetType = PRIMITIVE_WRAPPERS.getOrDefault(type, type);
		if (!targetType.isInstance(raw)) {
			return def;
		}

		return (T) targetType.cast(raw);
	}

	public static HashProperties fromString(final String data) {
		HashProperties properties = new HashProperties();
		if (data == null || data.isEmpty()) {
			return properties;
		}

		List<String> parts = extractStringData(data);
		for (String element : parts) {
			String[] entry = element.split("=", 2);
			if (entry.length < 2 || entry[1].isEmpty()) {
				continue;
			}

			String key = entry[0];
			char rawType = entry[1].charAt(0);
			String rawValue = entry[1].substring(1);

			String unescapedValue = rawValue
					.replace("\\&", "&")
					.replace("\\\\", "\\");

			switch (rawType) {
				case 'B' -> properties.set(key, unescapedValue.equals("true"));
				case 'b' -> properties.set(key, Byte.parseByte(unescapedValue));
				case 's' -> properties.set(key, Short.parseShort(unescapedValue));
				case 'i' -> properties.set(key, Integer.parseInt(unescapedValue));
				case 'l' -> properties.set(key, Long.parseLong(unescapedValue));
				case 'f' -> properties.set(key, Float.parseFloat(unescapedValue));
				case 'd' -> properties.set(key, Double.parseDouble(unescapedValue));
				case 'I' -> properties.set(key, new BigInteger(unescapedValue));
				case 'D' -> properties.set(key, new BigDecimal(unescapedValue));
				case 'c' -> {
					if (!unescapedValue.isEmpty()) {
						properties.set(key, unescapedValue.charAt(0));
					}
				}
				case 'S' -> properties.set(key, unescapedValue);
			}
		}

		return properties;
	}

	private static List<String> extractStringData(final String data) {
		List<String> parts = new ArrayList<>();
		int lastIndex = 0;

		Matcher matcher = Pattern.compile("&").matcher(data);

		while (matcher.find()) {
			int ampIndex = matcher.start();

			int barCounter = 0;
			int i = ampIndex - 1;
			while (i >= 0 && data.charAt(i) == '\\') {
				barCounter++;
				i--;
			}

			if (barCounter % 2 == 0) {
				parts.add(data.substring(lastIndex, ampIndex));
				lastIndex = matcher.end();
			}
		}

		parts.add(data.substring(lastIndex));
		return parts;
	}

	public static HashProperties cloneOf(final HashProperties properties) {
		HashProperties clone = new HashProperties();
		clone.values.putAll(properties.values);

		return clone;
	}
}