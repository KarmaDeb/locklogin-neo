package com.github.karmadeb.locklogin.neo.bukkit.events;

import com.github.karmadeb.locklogin.neo.api.LockLogin;
import com.github.karmadeb.locklogin.neo.api.bukkit.event.player.PlayerSessionInitEvent;
import com.github.karmadeb.locklogin.neo.api.bukkit.event.player.PlayerSessionLayerEvent;
import com.github.karmadeb.locklogin.neo.api.bukkit.event.player.PlayerSessionStateEvent;
import com.github.karmadeb.locklogin.neo.api.bukkit.observer.Observer;
import com.github.karmadeb.locklogin.neo.api.bukkit.observer.routine.RoutineHandle;
import com.github.karmadeb.locklogin.neo.api.security.authentication.AuthLayer;
import com.github.karmadeb.locklogin.neo.api.security.authentication.AuthLayer.Result;
import com.github.karmadeb.locklogin.neo.api.security.authentication.AuthSession;
import com.github.karmadeb.locklogin.neo.api.security.authentication.AuthSession.Stage;
import com.github.karmadeb.locklogin.neo.common.audience.AudienceLegacyPlatform;
import com.github.karmadeb.locklogin.neo.common.i18n.keys.Keys;
import net.kyori.adventure.text.minimessage.translation.Argument;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.Contract;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

public final class PlayerJoinListener implements Listener {

	private final LockLogin<Player> api = LockLogin.get();
	private final JavaPlugin plugin;

	@Contract("null -> fail")
	public PlayerJoinListener(final JavaPlugin plugin) {
		this.plugin = Objects.requireNonNull(plugin);
	}

	@EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
	public void onJoin(final PlayerJoinEvent event) {
		Player player = event.getPlayer();

		AuthSession<Player> session = api.persistence().users().session(player);
		PlayerSessionInitEvent init = new PlayerSessionInitEvent(player, session);
		Bukkit.getPluginManager().callEvent(init);

		listenForChanges(session, player);
		session.subscribe((client, state) -> api.platform().scheduler().synchronize(() -> {
			PlayerSessionStateEvent e = new PlayerSessionStateEvent(client, session, state.from(), state.to());
			Bukkit.getPluginManager().callEvent(e);

			AuthLayer<?> fromLayer = state.from().layer();
			AuthLayer<?> toLayer = state.to().layer();
			if (!Objects.equals(fromLayer, toLayer)) {
				PlayerSessionLayerEvent e2 = new PlayerSessionLayerEvent(client, session, fromLayer, toLayer);
				Bukkit.getPluginManager().callEvent(e2);
			}
		}));

		session.start(player);
	}

	private void listenForChanges(final AuthSession<Player> session, final Player player) {
		AtomicReference<RoutineHandle<Player, Player>> lastTimeout = new AtomicReference<>();
		Observer.forPlayer(plugin, player).observe(PlayerSessionLayerEvent.class, (action, handler) -> {
			RoutineHandle<Player, Player> handle = lastTimeout.get();
			if (handle != null) {
				handle.cancel();
			}

			AuthLayer<?> layer = action.getCurrent();
			if (layer == null) {
				return;
			}

			layer.timeout().ifPresent(time -> {
				AtomicInteger remaining = new AtomicInteger(time);
				RoutineHandle<Player, Player> h = Observer.forPlayer(plugin, player).onEach(20,
						(_, scheduler) -> {
							int rest;
							if (session.stage().equals(Stage.PENDING)) {
								rest = remaining.getAndDecrement();
							} else {
								rest = remaining.get();
							}

							if (rest <= 0) {
								session.complete(Result.KICK.reason(
										Keys.locklogin.internals.commands.auth.timeout
								));

								handler.cancel();
								scheduler.cancel();
								return;
							}

							String title = AudienceLegacyPlatform.get().resolve(player,
									Keys.locklogin.internals.commands.auth.title(layer),
									Argument.numeric("time", rest));
							String subtitle = AudienceLegacyPlatform.get().resolve(player,
									Keys.locklogin.internals.commands.auth.subtitle(layer),
									Argument.numeric("time", rest));

							// Okay maybe I am starting to hate bukkit for its too old text API, but adventure
							// team too for dropping support to bukkit platform. This might need some kind of
							// "abstraction" so paper does not need to do this magic title rendereing
							player.sendTitle(title, subtitle, 0, 25, 0);
						});
				lastTimeout.set(h);
			});
		});
	}
}
