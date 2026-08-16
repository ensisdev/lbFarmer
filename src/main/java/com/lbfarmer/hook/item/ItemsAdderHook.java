package com.lbfarmer.hook.item;

import com.lbfarmer.hook.ReflectiveAccess;
import org.bukkit.inventory.ItemStack;
import java.util.Optional;

/** Optional ItemsAdder adapter; no ItemsAdder classes are linked at load time. */
public final class ItemsAdderHook implements CustomItemHook {
    private static final String API = "dev.lone.itemsadder.api.CustomStack";
    @Override public String providerName() { return "ItemsAdder"; }
    @Override public boolean isAvailable() { return ReflectiveAccess.type(API).isPresent(); }
    @Override public Optional<ItemStack> getItem(String id) {
        if (!validId(id)) return Optional.empty();
        return ReflectiveAccess.type(API).flatMap(c -> ReflectiveAccess.call(c, "getInstance", id))
                .flatMap(o -> ReflectiveAccess.call(o, "getItemStack"))
                .filter(ItemStack.class::isInstance).map(ItemStack.class::cast).map(ItemStack::clone);
    }
}
