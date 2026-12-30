package com.github.karmadeb.locklogin.neo.common.auth.locale;

import com.github.karmadeb.locklogin.neo.api.i18n.Localization;
import com.github.karmadeb.locklogin.neo.api.i18n.bundle.LocaleBundle;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;

public final class AuthLocaleInternals extends Localization {

	/**
	 * Initialize the localization
	 *
	 * @param bundle the localization bundle
	 */
	@Override
	public void init(final @NotNull LocaleBundle bundle) {
		bundle.writer(Locale.ENGLISH)
				.write("locklogin.internals.commands.auth.password-login.title", "<gray>You have</gray>")
				.write("locklogin.internals.commands.auth.password-login.subtitle", "<white><time></white><gray> second(s) to login</gray>")
				.write("locklogin.internals.commands.auth.password-register.title", "<gray>You have</gray>")
				.write("locklogin.internals.commands.auth.password-register.subtitle", "<white><time></white><gray> second(s) to register</gray>");

		bundle.writer(Locale.of("es"))
				.write("locklogin.internals.commands.auth.password-login.title", "<gray>Tienes</gray>")
				.write("locklogin.internals.commands.auth.password-login.subtitle", "<white><time></white><gray> segundo(s) para hacer login</gray>")
				.write("locklogin.internals.commands.auth.password-register.title", "<gray>Tienes</gray>")
				.write("locklogin.internals.commands.auth.password-register.subtitle", "<white><time></white><gray> segundo(s) para registrarte</gray>");
	}
}
