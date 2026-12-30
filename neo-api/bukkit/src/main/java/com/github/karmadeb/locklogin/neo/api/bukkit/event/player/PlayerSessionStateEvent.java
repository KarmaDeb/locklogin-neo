package com.github.karmadeb.locklogin.neo.api.bukkit.event.player;

import com.github.karmadeb.locklogin.neo.api.security.authentication.AuthSession;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.jetbrains.annotations.NotNull;

/**
 * This event is called whenever a player session state changes
 */
@SuppressWarnings("unused")
public final class PlayerSessionStateEvent extends PlayerEvent {

	private static final HandlerList HANDLER_LIST = new HandlerList();
    private final AuthSession<Player> session;
	private final AuthSession.LayerStage old;
	private final AuthSession.LayerStage current;

	public PlayerSessionStateEvent(final @NotNull Player who,
								   final @NotNull AuthSession<Player> session,
								   final @NotNull AuthSession.LayerStage oldStage,
								   final @NotNull AuthSession.LayerStage newStage) {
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
	 * Get the player old session stage
	 * @return the old stage
	 */
	@NotNull
	public AuthSession.LayerStage getOldStage() {
		return this.old;
	}

	/**
	 * Get the player new session stage
	 * @return the new stage
	 */
	@NotNull
	public AuthSession.LayerStage getNewStage() {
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
