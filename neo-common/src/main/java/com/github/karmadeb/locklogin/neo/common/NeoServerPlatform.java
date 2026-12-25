package com.github.karmadeb.locklogin.neo.common;

import com.github.karmadeb.locklogin.neo.api.NamespacedIdentity;
import com.github.karmadeb.locklogin.neo.api.agnostic.PlatformLogger;
import com.github.karmadeb.locklogin.neo.api.agnostic.PlatformScheduler;
import com.github.karmadeb.locklogin.neo.api.agnostic.ServerPlatform;

import java.nio.file.Path;

@SuppressWarnings("unused")
public record NeoServerPlatform(NamespacedIdentity id,
								Class<?> provider,
								Path directory,
								PlatformScheduler scheduler,
								PlatformLogger logger) implements ServerPlatform {
}
