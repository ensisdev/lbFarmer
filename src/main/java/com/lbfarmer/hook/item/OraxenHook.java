package com.lbfarmer.hook.item;

import com.lbfarmer.hook.ReflectiveAccess;
import org.bukkit.inventory.ItemStack;
import java.util.Optional;

/** Optional Oraxen adapter; no Oraxen classes are linked at load time. */
public final class OraxenHook implements CustomItemHook {
    private static final String API = "io.th0rgal.oraxen.api.OraxenItems";
    @Override public String providerName() { return "Oraxen"; }
    @Override public boolean isAvailable() { return ReflectiveAccess.type(API).isPresent(); }
    @Override public Optional<ItemStack> getItem(String id) {
        if (!validId(id)) return Optional.empty();
        String key = id.substring(id.indexOf(':') + 1);
        return ReflectiveAccess.type(API).flatMap(c -> ReflectiveAccess.call(c, "getItemById", key))
                .flatMap(builder -> ReflectiveAccess.callAny(builder, new String[]{"build", "buildItem"}))
                .filter(ItemStack.class::isInstance).map(ItemStack.class::cast).map(ItemStack::clone);
    }
}
