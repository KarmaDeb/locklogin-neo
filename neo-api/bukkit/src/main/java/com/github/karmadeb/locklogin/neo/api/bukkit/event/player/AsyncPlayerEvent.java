package com.github.karmadeb.locklogin.neo.api.bukkit.event.player;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

public abstract class AsyncPlayerEvent extends Event {

	private static final HandlerList HANDLER_LIST = new HandlerList();

	private final Player player;

	public AsyncPlayerEvent(final Player who) {
		super(true);
		this.player = who;
	}

	public Player getPlayer() {
		return this.player;
	}

	@Override
	public @NotNull HandlerList getHandlers() {
		return HANDLER_LIST;
	}

	public static HandlerList getHandlerList() {
		return HANDLER_LIST;
	}
}
