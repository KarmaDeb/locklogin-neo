package com.github.karmadeb.locklogin.neo.common.i18n.keys.locklogin.internals.commands;

import com.github.karmadeb.locklogin.neo.common.i18n.keys.Key;
import com.github.karmadeb.locklogin.neo.common.i18n.keys.locklogin.internals.commands.auth.AuthKey;

public final class CommandKey extends Key {

	public final String busy = build("busy");
	public final String unknown = build("unknown");
	public final String playeronly = build("playeronly");
	public final String timeout = build("timeout");
	public final AuthKey auth;

	public CommandKey(String key) {
		super(String.format("%s.commands", key));
		this.auth = new AuthKey(this.label);
	}
}
