package com.lbfarmer.hook.stacker;

import com.lbfarmer.hook.ReflectiveAccess;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Reflective RoseStacker / WildStacker bridge with safe default fallback. */
public final class ReflectiveStackerHook implements StackerHook {
    private final String provider;
    private final String stackClass;

    public ReflectiveStackerHook(String provider, String stackClass) {
        this.provider = Objects.requireNonNull(provider);
        this.stackClass = Objects.requireNonNull(stackClass);
    }

    @Override public String providerName() { return provider; }
    @Override public boolean isAvailable() {
        return Bukkit.getPluginManager().getPlugin(provider) != null && ReflectiveAccess.hasClass(stackClass);
    }
    @Override public int entityAmount(Entity entity) {
        if (!isAvailable() || entity == null) return 1;
        try {
            Object v = ReflectiveAccess.callStatic(stackClass, "getStackSize", new Class<?>[]{Entity.class}, entity);
            if (v instanceof Number n) return Math.max(1, n.intValue());
        } catch (Exception ignored) { }
        return 1;
    }
    @Override public List<ItemStack> splitDrops(Entity entity, List<ItemStack> drops) {
        int amount = Math.max(1, entityAmount(entity));
        if (amount <= 1 || drops == null) return drops == null ? List.of() : drops;
        List<ItemStack> out = new ArrayList<>(drops.size() * 2);
        for (ItemStack drop : drops) {
            if (drop == null) continue;
            ItemStack copy = drop.clone();
            copy.setAmount(Math.min(drop.getMaxStackSize(), drop.getAmount() * amount));
            out.add(copy);
        }
        return out;
    }
}
