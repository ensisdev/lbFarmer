package com.lbfarmer.hook.stacker;

import org.bukkit.entity.Entity;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/** Stacker bridge ported from uxmFarmer's StackerHook (RoseStacker / WildStacker). */
public interface StackerHook {
    String providerName();
    boolean isAvailable();
    /** True amount represented by a stacked entity drop. */
    int entityAmount(Entity entity);
    /** True amount represented by a stacked item. Defaults to stack size. */
    default int itemAmount(ItemStack stack) { return stack == null ? 0 : stack.getAmount(); }
    /** Split drops for stacked kills. */
    default List<ItemStack> splitDrops(Entity entity, List<ItemStack> drops) { return drops; }
}
