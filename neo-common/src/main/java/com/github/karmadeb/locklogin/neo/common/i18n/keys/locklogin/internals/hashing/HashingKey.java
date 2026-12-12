package com.github.karmadeb.locklogin.neo.common.i18n.keys.locklogin.internals.hashing;

import com.github.karmadeb.locklogin.neo.common.i18n.keys.Key;

public final class HashingKey extends Key {

	public final String unknown = build("unknown");

	public HashingKey(final String key) {
		super(String.format("%s.hashing", key));
	}
}
