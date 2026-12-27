package com.github.karmadeb.locklogin.neo.common.i18n.keys.locklogin.internals;

import com.github.karmadeb.locklogin.neo.common.i18n.keys.Key;
import com.github.karmadeb.locklogin.neo.common.i18n.keys.locklogin.internals.commands.CommandKey;
import com.github.karmadeb.locklogin.neo.common.i18n.keys.locklogin.internals.hashing.HashingKey;
import net.kyori.adventure.text.Component;

public final class InternalKey extends Key {

	public final String prefix = build("prefix");
	public final String error = build("error");
	public final CommandKey commands;
	public final HashingKey hashing;

	public InternalKey(String key) {
		super(String.format("%s.internals", key));
		this.commands = new CommandKey(this.label);
		this.hashing = new HashingKey(this.label);
	}
}
