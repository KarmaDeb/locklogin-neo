package com.github.karmadeb.locklogin.neo.common.i18n;

import com.github.karmadeb.locklogin.neo.api.i18n.bundle.LocaleReader;
import com.github.karmadeb.locklogin.neo.api.i18n.phrase.Phrase;
import com.github.karmadeb.locklogin.neo.api.i18n.phrase.Placeholders;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.minimessage.translation.MiniMessageTranslator;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;

/**
 * Adventure simplifies a lot the usage of translations through
 * the code source. So {@link LocalizationRegistry} and {@link Placeholders}
 * stays for the API users who don't want to rely on adventure, but
 * we will use adventure chat anyway.
 */
public final class NeoTranslationBundle extends MiniMessageTranslator {

	private final Placeholders placeholders = Placeholders.parser();
	private final LocalizationRegistry registry;

	public NeoTranslationBundle(final LocalizationRegistry registry) {
		this.registry = registry;
	}

	/**
	 * Returns a raw MiniMessage string for the given key.
	 *
	 * <p>If no string is found for the given key, returning {@code null} will use the
	 * {@link TranslatableComponent#fallback() translatable component's fallback} (or the
	 * key itself).</p>
	 *
	 * @param key    the key
	 * @param locale the locale
	 * @return the resulting MiniMessage string
	 * @since 4.20.0
	 */
	@Override
	protected @NotNull String getMiniMessageString(final @NotNull String key, final @NotNull Locale locale) {
		Locale simplified = Locale.of(locale.getLanguage());
		LocaleReader reader = this.registry.bundle(simplified);
		Phrase[] phrases = reader.get(key);

		return String.join("\n", placeholders.apply(phrases));
	}

	/**
	 * A key identifying this translation source.
	 *
	 * <p>Intended to be used for display to users.</p>
	 *
	 * @return an identifier for this translation source
	 * @since 4.0.0
	 */
	@Override
	public @NotNull Key name() {
		return Key.key("locklogin", "resource-bundle");
	}

	/**
	 * Checks if this translator can translate the given key and locale pair.
	 *
	 * @param key    the key
	 * @param locale the locale
	 * @return {@code true} if this translator will return a non-null value for either of
	 * the two {@code translate} methods
	 * @since 4.20.0
	 */
	@Override
	public boolean canTranslate(final @NotNull String key, final @NotNull Locale locale) {
		Locale simplified = Locale.of(locale.getLanguage());

		LocaleReader reader = registry.bundle(simplified);
		return reader.defined(key);
	}
}