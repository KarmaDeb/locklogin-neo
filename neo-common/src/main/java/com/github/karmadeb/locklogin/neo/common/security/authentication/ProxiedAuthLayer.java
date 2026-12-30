package com.github.karmadeb.locklogin.neo.common.security.authentication;

import com.github.karmadeb.locklogin.neo.api.NamespacedIdentity;
import com.github.karmadeb.locklogin.neo.api.player.PlayerAdapter;
import com.github.karmadeb.locklogin.neo.api.player.PlayerAdapterFactory;
import com.github.karmadeb.locklogin.neo.api.security.authentication.AuthLayer;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.Optional;

public class ProxiedAuthLayer<T> implements AuthLayer<T> {

	private final Class<T> type;
	private final AuthLayer<PlayerAdapter> adapter;

	@Contract("null, _ -> fail; _, null -> fail")
	public ProxiedAuthLayer(final Class<T> type, final AuthLayer<PlayerAdapter> adapter) {
		this.type = Objects.requireNonNull(type);
		this.adapter = Objects.requireNonNull(adapter);
	}

	/**
	 * Get the layer type. This is essentially required
	 * for in-runtime validation of player object type
	 * before calling to {@link #challenge(Object)}. It's important
	 * to specify the object type correctly, for instance
	 * {@code org.bukkit.entity.Player.class} for Bukkit.
	 * Alternatively, you can use the experimental "neo-api-bridge"
	 * API to have a "centralized" way of interacting with players
	 * and the server object, even though it is not currently recommended
	 *
	 * @return the layer type
	 */
	@Override
	public @NotNull Class<T> type() {
		return this.type;
	}

	/**
	 * Get the layer id
	 *
	 * @return the ID of the layer
	 */
	@Override
	public @NotNull NamespacedIdentity id() {
		return this.adapter.id();
	}

	/**
	 * Determines if this layer is registered
	 * automatically
	 *
	 * @return if the layer is registered
	 */
	@Override
	public boolean autoRegister() {
		return this.adapter.autoRegister();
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
		return this.adapter.required();
	}

	/**
	 * Get an array of IDs to register this layer
	 * before on. This is ignored unless registered
	 * through the registry
	 *
	 * @return the IDs to register the layer before
	 */
	@Override
	public NamespacedIdentity @NotNull [] before() {
		return this.adapter.before().clone();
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
		return this.adapter.timeout();
	}

	/**
	 * Evaluates this predicate on the given argument.
	 *
	 * @param player the input argument
	 * @return {@code true} if the input argument matches the predicate,
	 * otherwise {@code false}
	 */
	@Override
	public boolean test(final T player) {
		PlayerAdapter adapter = PlayerAdapterFactory.adapt(player).orElse(null);
		if (adapter == null) {
			return false;
		}

		return this.adapter.test(adapter);
	}

	/**
	 * Evaluates if this layer can run the specified command.
	 * By default, every layer allows for any command. However,
	 * this behavior should and can be changed. Look at essentials
	 * auth layers for examples
	 *
	 * @param label the command label
	 * @return if the command can be run
	 */
	@Override
	public boolean canRun(final String label) {
		return this.adapter.canRun(label);
	}

	/**
	 * Appends an extra command to the list of commands this
	 * layer allows to execute. The final decision is completely
	 * up to the layer, meaning a layer could simply not implement
	 * this method to deny any "sutile" command whitelist. Once a
	 * sutile run is allowed, it cannot be denied back unless the layer
	 * logic does so
	 *
	 * @param label the command to include
	 */
	@Override
	public void addSutileRun(final String label) {
		this.adapter.addSutileRun(label);
	}

	@Override
	public @NotNull AuthLayer.Hook challenge(final @NotNull T player) {
		PlayerAdapter adapter = PlayerAdapterFactory.adapt(player).orElse(null);
		if (adapter == null) {
			return Hook.completed(Result.SILENT.reason("Failed to adapt client"));
		}

		return this.adapter.challenge(adapter);
	}
}
