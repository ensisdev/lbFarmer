package com.lbfarmer.listener;

import com.lbfarmer.config.ConfigManager;
import com.lbfarmer.config.ItemConfig;
import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.farmer.FarmerManager;
import com.lbfarmer.hook.HookManager;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Routes mob drops into farmers with SpawnerKiller enabled.
 * Ported behaviors: configurable mob whitelist, spawner-only flag
 * and stacker-multiplied drops.
 */
public final class SpawnerKillerListener implements Listener {
    private final FarmerManager farmers;
    private final int radius;
    private volatile ConfigManager configs;
    private volatile HookManager hooks;

    public SpawnerKillerListener(FarmerManager farmers, int radius) {
        this.farmers = Objects.requireNonNull(farmers);
        this.radius = Math.max(0, radius);
    }

    public void setConfigs(ConfigManager configs) { this.configs = configs; }
    public void setHooks(HookManager hooks) { this.hooks = hooks; }

    @EventHandler(ignoreCancelled = true)
    public void onDeath(EntityDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity == null) return;
        if (onlySpawnerMobs()) {
            try {
                if (!entity.fromMobSpawner()) return;
            } catch (Throwable ignored) {
                return;
            }
        }
        if (!whitelisted(entity.getType().name())) return;
        List<ItemStack> drops = event.getDrops();
        if (drops == null || drops.isEmpty()) return;

        HookManager h = hooks;
        if (h != null && h.stacker().isPresent() && h.stacker().get().isAvailable())
            drops = h.stacker().get().splitDrops(entity, drops);

        Farmer target = null;
        for (Farmer farmer : farmers.values()) {
            if (!farmer.isCollecting() || !farmer.hasModule("spawnerkiller")) continue;
            if (!sameWorld(farmer, entity)) continue;
            if (distanceSquared(farmer, entity) > (double) radius * radius) continue;
            target = farmer;
            break;
        }
        if (target == null) return;

        long capacity = target.getLevel().capacity();
        for (ItemStack drop : drops) {
            long leftover = capacity - target.totalAmount();
            if (leftover <= 0) break;
            long accepted = Math.min(drop.getAmount(), leftover);
            if (accepted > 0) target.addStock(ItemConfig.normalize(drop.getType().name()), accepted);
        }
        drops.clear();
    }

    private boolean onlySpawnerMobs() {
        try {
            return configs != null && configs.moduleRaw("spawnerkiller").getBoolean("only-spawner-mobs", true);
        } catch (Exception e) {
            return true;
        }
    }

    private boolean whitelisted(String entityType) {
        try {
            if (configs == null) return true;
            List<String> mobs = configs.moduleRaw("spawnerkiller").getStringList("mobs");
            if (mobs == null || mobs.isEmpty()) return true;
            Set<String> normalized = mobs.stream().map(s -> s.toUpperCase(Locale.ROOT)).collect(Collectors.toSet());
            return normalized.contains(entityType.toUpperCase(Locale.ROOT));
        } catch (Exception e) {
            return true;
        }
    }

    private boolean sameWorld(Farmer farmer, Entity entity) {
        return entity.getWorld() != null && farmer.getWorldId().equals(entity.getWorld().getUID());
    }

    private double distanceSquared(Farmer farmer, Entity entity) {
        double dx = farmer.getX() - entity.getLocation().getX();
        double dy = farmer.getY() - entity.getLocation().getY();
        double dz = farmer.getZ() - entity.getLocation().getZ();
        return dx * dx + dy * dy + dz * dz;
    }
}
