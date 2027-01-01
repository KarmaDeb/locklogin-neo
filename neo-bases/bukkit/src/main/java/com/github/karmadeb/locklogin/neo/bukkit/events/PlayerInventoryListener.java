package com.github.karmadeb.locklogin.neo.bukkit.events;

import com.github.karmadeb.locklogin.neo.api.LockLogin;
import com.github.karmadeb.locklogin.neo.api.security.authentication.AuthSession;
import com.github.karmadeb.locklogin.neo.api.security.authentication.AuthSession.Stage;
import com.github.karmadeb.locklogin.neo.api.user.metadata.Metadata;
import com.github.karmadeb.locklogin.neo.api.user.metadata.MetadataHolder;
import com.github.karmadeb.locklogin.neo.bukkit.BukkitMetadataTypes;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.inventory.Inventory;

import java.util.Objects;

public class PlayerInventoryListener implements Listener {

	private final LockLogin<Player> api = LockLogin.get();

	@EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
	public void onPlayerInventoryOpen(InventoryOpenEvent event) {
		HumanEntity entity = event.getPlayer();
		if (!(entity instanceof Player player)) {
			return;
		}

		AuthSession<Player> session = api.persistence().users().session(player);
		if (session.stage().equals(Stage.FINISHED)) {
			return;
		}

		Metadata metadata = api.persistence().users().metadata(player);

		Inventory bypass = metadata.get("bypass-inventory",
				BukkitMetadataTypes.INVENTORY)
				.flatMap(MetadataHolder::get)
				.orElse(null);
		Inventory inventory = event.getInventory();

		/*
		Apparently we can use the inventory#getHolder too, but that's discouraged for some reason and this
		is the preferred way (along witch checking the inventory title which I highly dislike).

		I honestly understand why changing the holder is discouraged, and is as simple as other plugin relying
		on #getHolder to not be a "special" class, for instance "Chest" is an InventoryHolder.
		 */
		event.setCancelled(!Objects.equals(bypass, inventory));
	}
}
