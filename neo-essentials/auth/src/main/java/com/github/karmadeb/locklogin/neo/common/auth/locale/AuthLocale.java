package com.github.karmadeb.locklogin.neo.common.auth.locale;

import com.github.karmadeb.locklogin.neo.api.i18n.Localization;
import com.github.karmadeb.locklogin.neo.api.i18n.bundle.LocaleBundle;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;

public final class AuthLocale extends Localization {

	/**
	 * Initialize the localization
	 *
	 * @param bundle the localization bundle
	 */
	@Override
	public void init(final @NotNull LocaleBundle bundle) {
		bundle.writer(Locale.ENGLISH)
				.write("auth.login.message", "&cPlease type &7/login&f <password>")
				.write("auth.register.message", "&cPlease type &7/register&f <password>")
				.write("auth.register.message.confirmation", "&cPlease type &7/register&f <password> <password>");

		bundle.writer(Locale.of("es"))
				.write("auth.login.message", "&cPor favor, usa &7/login&f <contraseña>")
				.write("auth.register.message", "&cPor favor, usa &7/register&f <contraseña>")
				.write("auth.register.message.confirmation", "&cPor favor, usa &7/register&f <contraseña> <contraseña>");
	}
}
