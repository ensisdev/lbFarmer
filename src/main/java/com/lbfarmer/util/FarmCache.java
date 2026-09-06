package com.lbfarmer.util;

import org.bukkit.Material;
import org.bukkit.block.data.Ageable;
import org.bukkit.inventory.ItemStack;

import java.util.Collection;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Precomputed farming metadata ported from uxmFarmer's ModernFarmCache.
 * Caches max-age per crop, drop prototypes and piston-check sets so hot
 * paths (growth events, harvest ticks) never touch the Bukkit registry
 * more than once per material.
 */
public final class FarmCache {
    private static final Set<Material> CROPS = EnumSet.of(
            Material.WHEAT, Material.CARROTS, Material.POTATOES, Material.BEETROOTS,
            Material.NETHER_WART, Material.SWEET_BERRY_BUSH, Material.COCOA,
            Material.MELON, Material.PUMPKIN, Material.SUGAR_CANE, Material.CACTUS,
            Material.BAMBOO, Material.MELON_STEM, Material.PUMPKIN_STEM);

    private final Map<Material, Integer> maxAge = new EnumMap<>(Material.class);
    private final Map<Material, List<ItemStack>> dropPrototype = new ConcurrentHashMap<>();
    private final Set<Material> pistonCheck = EnumSet.noneOf(Material.class);

    public FarmCache(Collection<String> harvestItems, Collection<String> pistonItems) {
        for (Material m : CROPS) {
            try {
                var data = m.createBlockData();
                if (data instanceof Ageable ageable) maxAge.put(m, ageable.getMaximumAge());
                else maxAge.put(m, -1);
            } catch (Exception ignored) { maxAge.put(m, -1); }
        }
        if (harvestItems != null) for (String raw : harvestItems) {
            Material m = Material.matchMaterial(raw);
            if (m != null) maxAge.putIfAbsent(m, -1);
        }
        if (pistonItems != null) for (String raw : pistonItems) {
            Material m = Material.matchMaterial(raw);
            if (m != null) pistonCheck.add(m);
        }
    }

    public boolean isCrop(Material m) { return m != null && maxAge.containsKey(m); }
    public int maxAge(Material m) { return maxAge.getOrDefault(m, -1); }
    public boolean needsPistonCheck(Material m) { return pistonCheck.contains(m); }

    /** Cached drop prototype (amounts normalized to 1 per stack entry). */
    public List<ItemStack> drops(Material m) {
        if (m == null) return List.of();
        return dropPrototype.computeIfAbsent(m, key -> {
            try {
                Collection<ItemStack> drops = new org.bukkit.inventory.ItemStack(key).getType().isItem()
                        ? List.of(new ItemStack(key)) : List.of();
                return List.copyOf(drops);
            } catch (Exception e) { return List.of(); }
        });
    }

    public Set<Material> crops() { return Set.copyOf(maxAge.keySet()); }
}
