package com.github.karmadeb.locklogin.neo.common.bootstrap;

public interface Bootstrap {

	default void onLoad() {}

	default void onEnable() {}

	default void onDisable() {}
}
