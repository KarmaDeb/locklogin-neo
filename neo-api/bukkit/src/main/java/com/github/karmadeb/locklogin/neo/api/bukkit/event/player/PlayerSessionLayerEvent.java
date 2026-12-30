package com.github.karmadeb.locklogin.neo.api.bukkit.event.player;

import com.github.karmadeb.locklogin.neo.api.security.authentication.AuthLayer;
import com.github.karmadeb.locklogin.neo.api.security.authentication.AuthSession;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * This event is called whenever a player session layer changes
 */
@SuppressWarnings("unused")
public final class PlayerSessionLayerEvent extends PlayerEvent {

	private static final HandlerList HANDLER_LIST = new HandlerList();
    private final AuthSession<Player> session;
	private final AuthLayer<?> old;
	private final AuthLayer<?> current;

	public PlayerSessionLayerEvent(final @NotNull Player who,
								   final @NotNull AuthSession<Player> session,
								   final @Nullable AuthLayer<?> oldStage,
								   final @Nullable AuthLayer<?> newStage) {
		super(who);
		this.session = session;
		this.old = oldStage;
		this.current = newStage;
	}

	/**
	 * Get the player session
	 * @return the session
	 */
	@NotNull
	public AuthSession<Player> getSession() {
		return this.session;
	}

	/**
	 * Get the player old layer
	 * @return the old layer
	 */
	@Nullable
	public AuthLayer<?> getPrevious() {
		return this.old;
	}

	/**
	 * Get the player new layer
	 * @return the new layer
	 */
	@Nullable
	public AuthLayer<?> getCurrent() {
		return this.current;
	}

	@Override
	public @NotNull HandlerList getHandlers() {
		return HANDLER_LIST;
	}

	public static HandlerList getHandlerList() {
		return HANDLER_LIST;
	}
}
