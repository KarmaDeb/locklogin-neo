package com.github.karmadeb.locklogin.neo.common.audience;

import net.kyori.adventure.audience.Audience;
import org.jetbrains.annotations.ApiStatus.Internal;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * The audience platform allows to obtain a kyori audience
 * object from a platform-agnostic API. This API being internal
 * means documentation may not reflect the complete behavior
 * @param <T> the command sender type object
 */
@Internal
public abstract class AudiencePlatform<T> {

	private static AudiencePlatform<?> platform;

	public void register() {
		AudiencePlatform.platform = this;
	}

	/**
	 * Get an audience
	 * @param sender the sender audience
	 * @return the audience
	 */
	@NotNull
	public abstract Audience audience(final T sender);

	/**
	 * Get an audience
	 * @param player the player audience
	 * @return the audience
	 */
	@NotNull
	public abstract Audience audience(final UUID player);

	@SuppressWarnings("unchecked")
	public static <T> AudiencePlatform<T> get() {
		return (AudiencePlatform<T>) platform;
	}
}
