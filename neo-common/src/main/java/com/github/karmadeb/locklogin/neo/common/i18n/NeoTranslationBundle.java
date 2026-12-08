package com.github.karmadeb.locklogin.neo.common.i18n;

import com.github.karmadeb.locklogin.neo.api.i18n.bundle.LocaleReader;
import com.github.karmadeb.locklogin.neo.api.i18n.phrase.Phrase;
import com.github.karmadeb.locklogin.neo.api.i18n.phrase.Placeholders;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentLike;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.TranslationArgument;
import net.kyori.adventure.translation.GlobalTranslator;
import net.kyori.adventure.translation.Translator;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Adventure simplifies a lot the usage of translations through
 * the code source. So {@link LocalizationRegistry} and {@link Placeholders}
 * stays for the API users who don't want to rely on adventure, but
 * we will use adventure chat anyway.
 */
public final class NeoTranslationBundle implements Translator {

	private final LocalizationRegistry registry;

	public NeoTranslationBundle(final LocalizationRegistry registry) {
		this.registry = registry;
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
	 * Gets a message format from a key and locale.
	 *
	 * <p>When used in the {@link GlobalTranslator}, this method is called only if
	 * {@link #translate(TranslatableComponent, Locale)} returns {@code null}.</p>
	 *
	 * @param key    a translation key
	 * @param locale a locale
	 * @return a message format or {@code null} to skip translation
	 * @since 4.0.0
	 */
	@Override
	public @NonNull MessageFormat translate(final @NotNull String key, final @NotNull Locale locale) {
		LocaleReader reader = registry.bundle(locale);
		Phrase[] phrases = reader.get(key);
		if (phrases.length == 1) {
			return new MessageFormat(phrases[0].message(), locale);
		}

		return new MessageFormat(String.join("\n", Placeholders.parser().apply(phrases)), locale);
	}

	/**
	 * Gets a translated component from a translatable component and locale.
	 *
	 * <p>Care should be taken to ensure you do not unintentionally remove the children or style of {@code component}.
	 * This can be avoided by copying over the children/style using the following code as an example:</p>
	 *
	 * <pre>{@code
	 * final Component myNewComponent = ...; // get your component here
	 * return myNewComponent
	 *   .append(component.children()) // ensure it has the original components children as well
	 *   .applyFallbackStyle(component.style()); // apply a "fallback" style
	 * }</pre>
	 *
	 * @param component a translatable component
	 * @param locale    a locale
	 * @return a translated component or {@code null} to use {@link #translate(String, Locale)} instead (if available)
	 * @since 4.13.0
	 */
	@Override
	public @NonNull Component translate(final @NotNull TranslatableComponent component, final @NotNull Locale locale) {
		LocaleReader reader = registry.bundle(locale);
		String translation = component.key();

		Phrase[] phrases = reader.get(translation);
		Placeholders placeholders = Placeholders.parser();
		for (TranslationArgument argument : component.arguments()) {
			Object value = argument.value();
			if (value instanceof Component c) {
				value = c.toString();
			}

			placeholders.with(argument.examinableName(), value);
		}
		String[] entries = placeholders.apply(phrases);
		Component translated = joinLines(entries);

		return translated
				.append(component.children())
				.applyFallbackStyle(component.style());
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
		LocaleReader reader = registry.bundle(locale);
		return reader.defined(key);
	}

	private Component joinLines(final String[] entries) {
		if (entries.length == 1) {
			return deserializeLine(entries[0]);
		}

		List<Component> parts = new ArrayList<>(entries.length * 2 - 1);
		for (int i = 0; i < entries.length; i++) {
			if (i > 0) {
				parts.add(Component.newline());
			}

			parts.add(deserializeLine(entries[i]));
		}

		return Component.textOfChildren(parts.toArray(ComponentLike[]::new));
	}

	private Component deserializeLine(final String line) {
		return Component.text(line);
	}
}
