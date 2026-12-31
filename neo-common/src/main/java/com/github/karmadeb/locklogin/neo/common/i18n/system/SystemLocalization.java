package com.github.karmadeb.locklogin.neo.common.i18n.system;

import com.github.karmadeb.locklogin.neo.api.i18n.Localization;
import com.github.karmadeb.locklogin.neo.api.i18n.bundle.LocaleBundle;
import com.github.karmadeb.locklogin.neo.common.i18n.keys.Keys;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;

public final class SystemLocalization extends Localization {

	/**
	 * Initialize the localization
	 *
	 * @param bundle the localization bundle
	 */
	@Override
	public void init(final @NotNull LocaleBundle bundle) {
		bundle.writer(Locale.ENGLISH)
				.write(Keys.locklogin.internals.prefix, "<light_purple>LockLogin</light_purple><gray>: ")
				.write(Keys.locklogin.internals.error, "<red>An internal problem occurred with LockLogin, please report this to an administrator</red>")
				.write(Keys.locklogin.internals.commands.busy, "<red>Please wait for termination of <gray><command></gray> before running another LockLogin command</red>")
				.write(Keys.locklogin.internals.commands.playeronly, "<red>We're sorry, but <gray><command></gray> can be run only by players</red>")
				.write(Keys.locklogin.internals.commands.timeout, "<red>Gave up running <gray><command></gray> after<gray> <time></gray> seconds</red>")
				.write(Keys.locklogin.internals.commands.unknown, "<red>Command <gray><command></gray> is unknown to LockLogin</red>")
				.write(Keys.locklogin.internals.commands.auth.already, "<red>You are already logged in</red>")
				.write(Keys.locklogin.internals.commands.auth.timeout, "<red>You took too much time to authenticate</red>")
				.write(Keys.locklogin.internals.hashing.unknown, "<red>A problem occurred while processing your request: <gray>Unknown hash algorithm (<white><id></white>)</gray></red>");

		bundle.writer(Locale.of("es"))
				.write(Keys.locklogin.internals.prefix, "<light_purple>LockLogin</light_purple><gray>: ")
				.write(Keys.locklogin.internals.error, "<red>Ocurrió un problema interno con LockLogin, por favor infórmalo a un administrador</red>")
				.write(Keys.locklogin.internals.commands.busy, "<red>Por favor, espera a que finalice <gray><command></gray> antes de ejecutar otro comando de LockLogin</red>")
				.write(Keys.locklogin.internals.commands.playeronly, "<red>Lo sentimos, pero <gray><command></gray> solo puede ser ejecutado por jugadores</red>")
				.write(Keys.locklogin.internals.commands.timeout, "<red>Se canceló la ejecución de <gray><command></gray> después de <gray><time></gray> segundos</red>")
				.write(Keys.locklogin.internals.commands.unknown, "<red>El comando <gray><command></gray> es desconocido para LockLogin</red>")
				.write(Keys.locklogin.internals.commands.auth.already, "<red>Ya has iniciado sesión</red>")
				.write(Keys.locklogin.internals.commands.auth.timeout, "<red>Has tardado demasiado en autenticarte</red>")
				.write(Keys.locklogin.internals.hashing.unknown, "<red>Ocurrió un problema al procesar tu solicitud: <gray>Algoritmo de hash desconocido (<white><id></white>)</gray></red>");
	}
}
