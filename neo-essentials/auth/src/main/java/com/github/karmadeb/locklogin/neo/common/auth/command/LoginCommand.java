package com.github.karmadeb.locklogin.neo.common.auth.command;

import com.github.karmadeb.locklogin.neo.api.Constants;
import com.github.karmadeb.locklogin.neo.api.LockLogin;
import com.github.karmadeb.locklogin.neo.api.NamespacedIdentity;
import com.github.karmadeb.locklogin.neo.api.security.HashManager.Purpose;
import com.github.karmadeb.locklogin.neo.api.security.HashMethod;
import com.github.karmadeb.locklogin.neo.api.security.authentication.AuthLayer;
import com.github.karmadeb.locklogin.neo.api.security.authentication.AuthLayer.Hook;
import com.github.karmadeb.locklogin.neo.api.security.authentication.AuthSession.Stage;
import com.github.karmadeb.locklogin.neo.api.security.hash.Hash;
import com.github.karmadeb.locklogin.neo.api.user.account.Account;
import com.github.karmadeb.locklogin.neo.common.auth.config.RegistrationConfig;
import com.github.karmadeb.locklogin.neo.common.auth.layer.PasswordLoginLayer;
import com.github.karmadeb.locklogin.neo.common.command.runner.CommandRunner;
import com.github.karmadeb.locklogin.neo.common.command.sender.AgnosticCommandSender;
import com.github.karmadeb.locklogin.neo.common.command.sender.AgnosticPlayerSender;
import com.github.karmadeb.locklogin.neo.common.i18n.keys.Keys;
import com.github.karmadeb.locklogin.neo.common.metadata.VirtualMetadata;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.translation.Argument;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Unmodifiable;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import static com.github.karmadeb.locklogin.neo.common.auth.AuthEntrypoint.CHALLENGE_METADATA_KEY;

public final class LoginCommand implements CommandRunner {

	private static final LockLogin<?> api = LockLogin.get();
	private final RegistrationConfig config;

	@Contract("null -> fail")
	public LoginCommand(final RegistrationConfig config) {
		this.config = Objects.requireNonNull(config);
	}

	/**
	 * Get the command label
	 *
	 * @return the label
	 */
	@Override
	public @NotNull String label() {
		return "login";
	}

	/**
	 * Execute the command
	 *
	 * @param sender the entity who issued the
	 *               command first
	 * @param args   the command arguments
	 */
	@Override
	public void apply(final @NotNull AgnosticCommandSender sender, final @NotNull @Unmodifiable List<String> args) {
    	if (!(sender instanceof AgnosticPlayerSender entity)) {
			sender.sendMessage(Component.translatable(Keys.locklogin.internals.commands.playeronly,
					Argument.string("command", this.label())));
			return;
		}

		VirtualMetadata<UUID> metadata = VirtualMetadata.metadata(sender.getUniqueId());
		Hook hook = metadata.get(CHALLENGE_METADATA_KEY, Hook.class).orElse(null);

		if (hook == null) {
			sender.sendMessage(Component.translatable(Keys.locklogin.internals.commands.auth.already));
			return;
		}

		if (args.isEmpty()) {
			sender.sendMessage(Component.translatable("auth.login.message"));
			return;
		}

		String password = args.getFirst();
		entity.session().stage(Stage.PROCESSING);

		String token = entity.account().get(Account.SECRET_PASSWORD).orElse(null);
		if (token == null) {
			entity.session().stage(Stage.PENDING);
			if (this.config.confirmPassword()) {
				sender.sendMessage(Component.translatable("auth.register.confirmation"));
			} else {
				sender.sendMessage(Component.translatable("auth.register.message"));
			}

			return;
		}

		try {
			Hash hash = Hash.fromString(token);
			NamespacedIdentity algorithm = NamespacedIdentity.create(
					hash.properties().getString(Constants.HASH_PROP_NAMESPACE_ID),
					hash.properties().getString(Constants.HASH_PROP_RESOURCE_ID)
			);

			Optional<HashMethod> resolvedMethod = api.hashes().get(algorithm, Purpose.PASSWORD);
			if (resolvedMethod.isEmpty()) {
				entity.session().stage(Stage.PENDING);
				sender.sendMessage(Component.translatable(Keys.locklogin.internals.hashing.unknown,
						Argument.string("id", algorithm.toString())));
				return;
			}

			HashMethod method = resolvedMethod.get();
			if (!method.verify(hash, password)) {
				entity.session().stage(Stage.PENDING);
				sender.sendMessage(Component.translatable("auth.login.incorrect"));

				return;
			}

			if (method.requiresUpdate(hash) || !algorithm.equals(this.config.algorithm())) {
				Hash newHash;
				if (!algorithm.equals(this.config.algorithm())) {
					api.platform().logger().debug(String.format(
							"Migrating password hashing algorithm for user %s from %s to %s",
							sender.getName(),
							method.id(),
							this.config.algorithm()
					));

					Optional<HashMethod> algorithmMethod = api.hashes().get(this.config.algorithm(), Purpose.PASSWORD);
					if (algorithmMethod.isEmpty()) {
						entity.session().stage(Stage.PENDING);
						sender.sendMessage(Component.translatable(Keys.locklogin.internals.hashing.unknown,
								Argument.string("id", algorithm.toString())));
						return;
					}

					HashMethod newMethod = resolvedMethod.get();
					newHash = newMethod.hash(password);
				} else {
					api.platform().logger().debug(String.format(
							"Updating hashing algorithm parameter spects for user %s password hash in %s",
							sender.getName(),
							method.id()
					));

					newHash = method.hash(password);
				}

				entity.account().put(Account.SECRET_PASSWORD, newHash.toString());
				entity.account().save();
			}

			metadata.unset(CHALLENGE_METADATA_KEY);
			sender.sendMessage(Component.translatable("auth.login.success"));

			api.platform().scheduler().runSync(hook);
		} catch (Throwable ex) {
			api.platform().logger().error("Uncaught exception while processing /login command", ex);

			entity.session().stage(Stage.PENDING);
			sender.sendMessage(Component.translatable(Keys.locklogin.internals.error));
		}
	}

	/**
	 * When this is false, if the command is issued
	 * by anyone who is not a player, it will fail
	 * with a generic message indicating that the command
	 * must be run by players
	 *
	 * @return if the command is for players only
	 */
	@Override
	public boolean playerOnly() {
		return true;
	}
}
