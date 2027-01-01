package com.github.karmadeb.locklogin.neo.bukkit;

import com.github.karmadeb.locklogin.neo.api.user.metadata.MetadataType;
import org.bukkit.inventory.Inventory;

@SuppressWarnings("unchecked")
public interface BukkitMetadataTypes<A> extends MetadataType<A> {

	MetadataType<Inventory> INVENTORY = () -> new Class[]{Inventory.class};
}
