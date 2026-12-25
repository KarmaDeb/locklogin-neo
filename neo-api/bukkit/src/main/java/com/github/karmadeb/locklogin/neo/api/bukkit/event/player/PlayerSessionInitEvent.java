package com.github.karmadeb.locklogin.neo.api.bukkit.event.player;

import com.github.karmadeb.locklogin.neo.api.security.authentication.AuthSession;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.jetbrains.annotations.NotNull;

/**
 * This event is called whenever a player session is initialized
 * for the first time
 */
@SuppressWarnings("unused")
public final class PlayerSessionInitEvent extends PlayerEvent {

	private static final HandlerList HANDLER_LIST = new HandlerList();
    private final AuthSession<Player> session;

	public PlayerSessionInitEvent(final @NotNull Player who, final @NotNull AuthSession<Player> session) {
		super(who);
		this.session = session;
	}

	/**
	 * Get the player session
	 * @return the session
	 */
	@NotNull
	public AuthSession<Player> getSession() {
		return this.session;
	}

	@Override
	public @NotNull HandlerList getHandlers() {
		return HANDLER_LIST;
	}

	public static HandlerList getHandlerList() {
		return HANDLER_LIST;
	}
}
