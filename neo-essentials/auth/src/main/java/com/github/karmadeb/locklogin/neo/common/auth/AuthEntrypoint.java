package com.github.karmadeb.locklogin.neo.common.auth;

import com.github.karmadeb.locklogin.neo.api.LockLogin;
import com.github.karmadeb.locklogin.neo.api.bukkit.observer.Observer;
import com.github.karmadeb.locklogin.neo.api.configuration.registry.ConfigFile;
import com.github.karmadeb.locklogin.neo.api.i18n.registry.LocaleDir;
import com.github.karmadeb.locklogin.neo.common.auth.command.LoginCommand;
import com.github.karmadeb.locklogin.neo.common.auth.command.RegisterCommand;
import com.github.karmadeb.locklogin.neo.common.auth.config.RegistrationConfig;
import com.github.karmadeb.locklogin.neo.common.auth.locale.AuthLocale;
import com.github.karmadeb.locklogin.neo.common.auth.layer.PasswordLoginLayer;
import com.github.karmadeb.locklogin.neo.common.auth.layer.PasswordRegisterLayer;
import com.github.karmadeb.locklogin.neo.common.command.CommandManager;
import com.github.karmadeb.locklogin.neo.common.command.runner.CommandRunner;
import com.mojang.brigadier.tree.LiteralCommandNode;
import me.lucko.commodore.Commodore;
import me.lucko.commodore.CommodoreProvider;
import me.lucko.commodore.file.CommodoreFileReader;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

@SuppressWarnings("unused")
public final class AuthEntrypoint {

	public static final String CHALLENGE_METADATA_KEY = "neo-challenge";
	private static final AtomicBoolean NOTICED = new AtomicBoolean(false);

	/**
	 * Logic to run after an extension has been loaded. This does not
	 * necessarily mean the extension is currently enabled, but just that
	 * LockLogin recognized it as an extension
	 */
	public void setupConfiguration() {
		LockLogin<?> api = LockLogin.get();

		api.configurations().append(ConfigFile.PLUGIN_CONFIG, new RegistrationConfig());
		api.localizations().append(LocaleDir.MESSAGES, new AuthLocale());
	}

	/**
	 * Logic to run after an extension has been enabled
	 * @param plugin the plugin
	 */
	public void setupBukkit(final JavaPlugin plugin) {
		LockLogin<?> api = LockLogin.get();

		RegistrationConfig config = api.configurations().part(ConfigFile.PLUGIN_CONFIG, RegistrationConfig.class)
				.orElseThrow();

		api.authLayers().register(new PasswordRegisterLayer(config));
		api.authLayers().register(new PasswordLoginLayer(config));

		registerCommand(plugin, () -> new LoginCommand(config));
		registerCommand(plugin, () -> new RegisterCommand(config));
	}

	private static void registerCommand(final JavaPlugin plugin, final Supplier<CommandRunner> runner) {
		CommandManager<Command> manager = CommandManager.get();
		CommandRunner cr = runner.get();

		manager.register(cr,
						"The command used for authenticating into an account through password")
				.ifPresent(command -> {
					if (CommodoreProvider.isSupported()) {
						plugin.getLogger().info(
								String.format("Registering command /%s through commodore", cr.label())
						);
						Commodore commodore = CommodoreProvider.getCommodore(plugin);
						registerCompletions(commodore, command);
					} else if (!NOTICED.compareAndSet(false, true)) {
						plugin.getLogger().warning("""
								Commodore is not supported, if you are not running on Paper or one of its forks, \
								we recommend you switching to it.
								""");
					}
				});
	}

	private static void registerCompletions(Commodore commodore, Command command) {
		LockLogin<?> api = LockLogin.get();

		try (InputStream stream = AuthEntrypoint.class.getResourceAsStream(String.format("/commands/%s.commodore",
				command.getLabel()))) {
			LiteralCommandNode<?> node = CommodoreFileReader.INSTANCE.parse(stream);
			commodore.register(command, node);
		} catch (IOException ex) {
			api.platform().logger().warn("Failed to setup commodore for command " + command.getLabel());
		}
	}
}
