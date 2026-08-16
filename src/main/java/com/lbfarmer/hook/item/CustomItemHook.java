package com.lbfarmer.hook.item;

import org.bukkit.inventory.ItemStack;
import java.util.Optional;

/** Resolves stable namespaced custom-item identifiers. */
public interface CustomItemHook {
    String providerName();
    boolean isAvailable();
    Optional<ItemStack> getItem(String id);
    default boolean validId(String id) { return id != null && id.matches("[a-z0-9._-]+:[a-z0-9/._-]+"); }
}
