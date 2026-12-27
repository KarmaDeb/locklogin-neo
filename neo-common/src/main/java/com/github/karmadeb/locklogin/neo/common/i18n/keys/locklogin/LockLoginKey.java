package com.github.karmadeb.locklogin.neo.common.i18n.keys.locklogin;

import com.github.karmadeb.locklogin.neo.common.i18n.keys.Key;
import com.github.karmadeb.locklogin.neo.common.i18n.keys.locklogin.internals.InternalKey;
import net.kyori.adventure.text.Component;

public final class LockLoginKey extends Key {

	public final InternalKey internals;

	public LockLoginKey() {
		super("locklogin");
		this.internals = new InternalKey(this.label);
	}
}
