package com.github.karmadeb.locklogin.neo.common.auth.command;

import com.github.karmadeb.locklogin.neo.api.LockLogin;
import com.github.karmadeb.locklogin.neo.api.security.HashManager.Purpose;
import com.github.karmadeb.locklogin.neo.api.security.HashMethod;
import com.github.karmadeb.locklogin.neo.api.security.authentication.AuthLayer.Hook;
import com.github.karmadeb.locklogin.neo.api.security.authentication.AuthSession.Stage;
import com.github.karmadeb.locklogin.neo.api.security.hash.Hash;
import com.github.karmadeb.locklogin.neo.api.user.account.Account;
import com.github.karmadeb.locklogin.neo.api.user.metadata.Metadata;
import com.github.karmadeb.locklogin.neo.api.user.metadata.MetadataHolder;
import com.github.karmadeb.locklogin.neo.api.user.metadata.MetadataType;
import com.github.karmadeb.locklogin.neo.common.auth.config.RegistrationConfig;
import com.github.karmadeb.locklogin.neo.common.auth.layer.PasswordLoginLayer;
import com.github.karmadeb.locklogin.neo.common.command.runner.CommandRunner;
import com.github.karmadeb.locklogin.neo.common.command.sender.AgnosticCommandSender;
import com.github.karmadeb.locklogin.neo.common.command.sender.AgnosticPlayerSender;
import com.github.karmadeb.locklogin.neo.common.i18n.keys.Keys;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.translation.Argument;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Unmodifiable;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static com.github.karmadeb.locklogin.neo.common.auth.AuthEntrypoint.CHALLENGE_METADATA_KEY;

public final class RegisterCommand implements CommandRunner {

	private static final LockLogin<?> api = LockLogin.get();
	private final RegistrationConfig config;

	@Contract("null -> fail")
	public RegisterCommand(final RegistrationConfig config) {
		this.config = Objects.requireNonNull(config);
	}

	/**
	 * Get the command label
	 *
	 * @return the label
	 */
	@Override
	public @NotNull String label() {
		return "register";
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

		Metadata metadata = entity.metadata();
		MetadataHolder<Hook> holder = metadata.get(CHALLENGE_METADATA_KEY, MetadataType.HOOK).orElse(null);
		if (holder == null || holder.get().isEmpty()) {
			sender.sendMessage(Component.translatable(Keys.locklogin.internals.commands.auth.already));
			return;
		}

		Hook hook = holder.get().get();

		if (entity.account().get(Account.SECRET_PASSWORD).isPresent()) {
			sender.sendMessage(Component.translatable("auth.login.message"));
			return;
		}

		int requiredArgs = this.config.confirmPassword() ? 2 : 1;
		if (args.size() < requiredArgs) {
			if (this.config.confirmPassword()) {
				sender.sendMessage(Component.translatable("auth.register.confirmation"));
			} else {
				sender.sendMessage(Component.translatable("auth.register.message"));
			}

			return;
		}

		String password = args.getFirst();
		if (this.config.confirmPassword()) {
			String confirmation = args.get(1);
			if (!password.equals(confirmation)) {
				sender.sendMessage(Component.translatable("auth.register.match"));
				return;
			}
		}

		entity.session().stage(Stage.PROCESSING);

		Optional<HashMethod> algorithmMethod = api.hashes().get(this.config.algorithm(), Purpose.PASSWORD);
		if (algorithmMethod.isEmpty()) {
			entity.session().stage(Stage.PENDING);
			sender.sendMessage(Component.translatable(Keys.locklogin.internals.hashing.unknown,
					Argument.string("id", this.config.algorithm().toString())));
			return;
		}

		try {
			HashMethod method = algorithmMethod.get();
			Hash hash = method.hash(password);

			entity.account().registeredAt(LocalDateTime.now(Clock.systemUTC()));
			entity.account().put(Account.SECRET_PASSWORD, hash.toString());
			entity.account().save().join();

			sender.sendMessage(Component.translatable("auth.register.success"));

			entity.session().disable(PasswordLoginLayer.ID);
			holder.remove();

			api.platform().scheduler().runSync(hook);
		} catch (Throwable ex) {
			api.platform().logger().error("Uncaught exception while processing /register command", ex);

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
