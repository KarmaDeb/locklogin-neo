package com.github.karmadeb.locklogin.neo.common.i18n.keys.locklogin.internals.commands.auth;

import com.github.karmadeb.locklogin.neo.common.i18n.keys.Key;

public final class AuthKey extends Key {

	public final String already = build("already");

	public AuthKey(String key) {
		super(String.format("%s.auth", key));
	}
}
