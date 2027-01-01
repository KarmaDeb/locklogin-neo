package com.github.karmadeb.locklogin.neo.common.auth.layer;

import com.github.karmadeb.locklogin.neo.api.LockLogin;
import com.github.karmadeb.locklogin.neo.api.NamespacedIdentity;
import com.github.karmadeb.locklogin.neo.api.player.PlayerAdapter;
import com.github.karmadeb.locklogin.neo.api.security.authentication.AuthSession;
import com.github.karmadeb.locklogin.neo.api.user.account.Account;
import com.github.karmadeb.locklogin.neo.api.user.metadata.Metadata;
import com.github.karmadeb.locklogin.neo.api.user.metadata.MetadataType;
import com.github.karmadeb.locklogin.neo.common.auth.config.RegistrationConfig;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static com.github.karmadeb.locklogin.neo.common.auth.AuthEntrypoint.CHALLENGE_METADATA_KEY;

public class PasswordLoginLayer extends PlayerAdapter.Layer {

	public static final NamespacedIdentity ID = NamespacedIdentity.locklogin("password-login");
	private final RegistrationConfig config;

	public PasswordLoginLayer(final RegistrationConfig config) {
		this.config = config;
	}

	/**
	 * Get the layer id
	 *
	 * @return the ID of the layer
	 */
	@Override
	public @NotNull NamespacedIdentity id() {
		return ID;
	}

	/**
	 * Determines if this layer is registered
	 * automatically
	 *
	 * @return if the layer is registered
	 */
	@Override
	public boolean autoRegister() {
		return true;
	}

	/**
	 * Determines if this layer is required. When false
	 * it means that regardless of {@link Result#KICK kick}
	 * failure, the user receives a message in chat in case
	 * of fail, unless reason is {@link Result#SILENT silent}
	 * or success
	 *
	 * @return if the layer is required
	 */
	@Override
	public boolean required() {
		return true;
	}

	/**
	 * Get the timeout for the player to complete
	 * the challenge. If not provided, no timeout
	 * is enabled
	 *
	 * @return the layer authentication timeout
	 */
	@Override
	public @NotNull Optional<Integer> timeout() {
		return this.config.loginTimeout();
	}

	/**
	 * Evaluates this predicate on the given argument.
	 *
	 * @param playerAdapter the input argument
	 * @return {@code true} if the input argument matches the predicate,
	 * otherwise {@code false}
	 */
	@Override
	public boolean test(final PlayerAdapter playerAdapter) {
		if (playerAdapter == null) {
			return false;
		}

		UUID uniqueId = playerAdapter.getUniqueId().orElse(null);
		if (uniqueId == null) {
			return false;
		}

		LockLogin<?> api = LockLogin.get();
		Optional<? extends Account> query = api.persistence().users().account(uniqueId).join();
		if (query.isEmpty()) {
			return false;
		}

		Account account = query.get();
		return account.registeredAt().isPresent();
	}

	/**
	 * Evaluates if this layer can run the specified command.
	 * By default, every layer allows for any command. However,
	 * this behavior should and can be changed
	 *
	 * @param label the command label
	 * @return if the command can be run
	 */
	@Override
	public boolean canRun(final String label) {
		return "login".equalsIgnoreCase(label);
	}

	/**
	 * Challenge the player. When the method returns true, the
	 * authentication passes, otherwise it fails. It's important to not
	 * misbehave this method in returning true instantly if the player
	 * does not apply for the challenge (i.e: an auth layer which is for
	 * staff members only). Instead, the {@link AuthSession#disable(NamespacedIdentity)}
	 * should be used in order to prevent dirtying the auditor logs.
	 *
	 * @param player the player to challenge
	 * @return the challenge result
	 */
	@Override
	public @NotNull Hook challenge(final @NotNull PlayerAdapter player) {
		Hook hook = new Hook();

		UUID uniqueId = player.getUniqueId().orElse(null);
		if (uniqueId == null) {
			return Hook.completed(Result.KICK.reason("Failed to properly adapt client"));
		}

		Object p = player.getUnderlyingPlayer().orElseThrow();
		Metadata metadata = LockLogin.get().persistence().users().metadata(p);
		metadata.get(CHALLENGE_METADATA_KEY, MetadataType.HOOK, 5, TimeUnit.MINUTES)
				.set(hook);

		return hook;
	}
}
