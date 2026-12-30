package com.github.karmadeb.locklogin.neo.common.i18n.keys.locklogin.internals.commands.auth;

import com.github.karmadeb.locklogin.neo.api.security.authentication.AuthLayer;
import com.github.karmadeb.locklogin.neo.common.i18n.keys.Key;

public final class AuthKey extends Key {

	public final String already = build("already");
	public final String timeout = build("timeout");

	public AuthKey(String key) {
		super(String.format("%s.auth", key));
	}

	public String title(final AuthLayer<?> layer) {
		return String.format("%s.%s.title", this.label, layer.id().resource());
	}

	public String subtitle(final AuthLayer<?> layer) {
		return String.format("%s.%s.subtitle", this.label, layer.id().resource());
	}
}
