package com.github.karmadeb.locklogin.neo.common.bukkit.audience;

import com.github.karmadeb.locklogin.neo.common.audience.AudienceLegacyPlatform;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.translation.GlobalTranslator;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;

public final class BukkitLegacyAudience extends AudienceLegacyPlatform<Player> {

	/**
	 * Resolve
	 *
	 * @param player    the player audience
	 * @param component the component to resolve
	 * @return the resolved value
	 */
	@Override
	public @NotNull String resolve(final Player player, final Component component) {
		Locale locale = Locale.forLanguageTag(player.getLocale()
				.replace("_", "-"));

		Component rendered = GlobalTranslator.renderer().render(component, locale);
		return LegacyComponentSerializer.legacySection()
				.serialize(rendered);
	}

	public static void registerPlatform() {
		new BukkitLegacyAudience().register();
	}
}
