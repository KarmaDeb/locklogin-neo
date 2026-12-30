package com.github.karmadeb.locklogin.neo.common.audience;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentLike;
import org.jetbrains.annotations.NotNull;

public abstract class AudienceLegacyPlatform <T> {

	private static AudienceLegacyPlatform<?> platform;

	public void register() {
		AudienceLegacyPlatform.platform = this;
	}

	/**
	 * Resolve
	 * @param player the player audience
	 * @param component the component to resolve
	 * @return the resolved value
	 */
	@NotNull
	public abstract String resolve(final T player, final Component component);

	/**
	 * Resolve
	 * @param player the player audience
	 * @param key the translatable key
	 * @param arguments the arguments
	 * @return the resolved value
	 */
	@NotNull
	public String resolve(final T player, final String key, final ComponentLike... arguments) {
		return this.resolve(
				player,
				Component.translatable(key, arguments)
		);
	}

	@SuppressWarnings("unchecked")
	public static <T> AudienceLegacyPlatform<T> get() {
		return (AudienceLegacyPlatform<T>) platform;
	}
}
