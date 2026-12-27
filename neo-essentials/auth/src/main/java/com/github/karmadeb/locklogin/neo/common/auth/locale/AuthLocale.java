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
				.write("locklogin.internals.command.auth.password-login.title", "<gray>You have</gray>")
				.write("locklogin.internals.command.auth.password-login.subtitle", "<white><time></white><gray> second(s) to login</gray>")
				.write("locklogin.internals.command.auth.password-register.title", "<gray>You have</gray>")
				.write("locklogin.internals.command.auth.password-register.subtitle", "<white><time></white><gray> second(s) to register</gray>")
				.write("auth.login.success", "<green>Successfully logged in. Thanks for playing</green>")
				.write("auth.login.message", "<red>Please type <gray>/login</gray><white> <password></white></red>")
				.write("auth.login.incorrect", "<red>Wrong password or user not registered, please try again</red>")
				.write("auth.register.success", "<green>Account created successfully. Thanks for playing</green>")
				.write("auth.register.message", "<red>Please type <gray>/register</gray><white> <password></white></red>")
				.write("auth.register.match", "<red>Passwords do not match, please try again</red>")
				.write("auth.register.confirmation", "<red>Please type <gray>/register</gray><white> <password> <password></white></red>");

		bundle.writer(Locale.of("es"))
				.write("locklogin.internals.command.auth.password-login.title", "<gray>Tienes</gray>")
				.write("locklogin.internals.command.auth.password-login.subtitle", "<white><time></white><gray> segundo(s) para hacer login</gray>")
				.write("locklogin.internals.command.auth.password-register.title", "<gray>Tienes</gray>")
				.write("locklogin.internals.command.auth.password-register.subtitle", "<white><time></white><gray> segundo(s) para registrarte</gray>")
				.write("auth.login.success", "<green>Sesión iniciada satisfactoriamente. Gracias por jugar</green>")
				.write("auth.login.message", "<red>Por favor, usa <gray>/login</gray><white> <contraseña></white></red>")
				.write("auth.login.incorrect", "<red>Contraseña incorrecta o usuario no registrado, porfavor inténtalo de nuevo</red>")
				.write("auth.register.success", "<green>Account created successfully. Thanks for playing</green>")
				.write("auth.register.message", "<red>Por favor, usa <gray>/register</gray><white> <contraseña></white></red>")
				.write("auth.register.match", "<red>Las contraseñas no coinciden, porfavor inténtalo de nuevo</red>")
				.write("auth.register.confirmation", "<red>Por favor, usa <gray>/register</gray><white> <contraseña> <contraseña></white></red>");
	}
}
