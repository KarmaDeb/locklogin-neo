package com.github.karmadeb.locklogin.neo.common.i18n.keys;

import org.jetbrains.annotations.Contract;

import java.util.Objects;

public abstract class Key {

	protected final String label;

	@Contract("null -> fail")
	protected Key(final String key) {
		this.label = Objects.requireNonNull(key);
	}

	public String build(final String key) {
		return String.format("%s.%s", this.label, key);
	}
}
