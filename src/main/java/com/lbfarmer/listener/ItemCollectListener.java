package com.lbfarmer.listener;

import com.lbfarmer.api.event.FarmerStorageFullEvent;
import com.lbfarmer.config.ConfigManager;
import com.lbfarmer.config.ItemConfig;
import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.farmer.FarmerManager;
import com.lbfarmer.hook.HookManager;
import com.lbfarmer.hook.region.RegionHook;
import com.lbfarmer.util.DebugService;
import com.lbfarmer.util.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.IntSupplier;
import java.util.function.ToIntFunction;

/**
 * Routes dropped items near a collecting farmer into its storage.
 * Ported behaviors from uxmFarmer: per-product model-data filters,
 * custom-item ids, player-drop gating, stacker multipliers and
 * remove-drops-if-full cleanup.
 */
public final class ItemCollectListener implements Listener {
    private static final long FULL_NOTIFY_COOLDOWN_MS = 5000L;

    private final FarmerManager farmers;
    private final HookManager hooks;
    private final ConfigManager configs;
    private final ToIntFunction<Farmer> radiusResolver;
    private final IntSupplier maxCollectRadius;
    private final Map<UUID, Long> playerDrops = new ConcurrentHashMap<>();
    private volatile DebugService debug;

    public ItemCollectListener(FarmerManager farmers, HookManager hooks, ConfigManager configs,
                               ToIntFunction<Farmer> radiusResolver, IntSupplier maxCollectRadius) {
        this.farmers = Objects.requireNonNull(farmers);
        this.hooks = Objects.requireNonNull(hooks);
        this.configs = Objects.requireNonNull(configs);
        this.radiusResolver = Objects.requireNonNull(radiusResolver);
        this.maxCollectRadius = Objects.requireNonNull(maxCollectRadius);
    }

    public void setDebug(DebugService debug) { this.debug = debug; }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerDrop(PlayerDropItemEvent event) {
        if (event.getItemDrop() != null)
            playerDrops.put(event.getItemDrop().getUniqueId(), System.currentTimeMillis() + 60_000L);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    public void onItemSpawn(ItemSpawnEvent event) {
        Item item = event.getEntity();
        if (item == null) return;
        Location loc = item.getLocation();
        UUID worldUid = loc.getWorld() == null ? null : loc.getWorld().getUID();
        if (worldUid == null) return;
        double x = loc.getX(), y = loc.getY(), z = loc.getZ();
        int chunkRadius = (Math.max(0, maxCollectRadius.getAsInt()) + 15) / 16 + 1;
        Farmer target = null;
        for (Farmer farmer : farmers.farmersNearChunk(worldUid, loc.getBlockX() >> 4, loc.getBlockZ() >> 4, chunkRadius)) {
            if (!farmer.isCollecting()) continue;
            int radius = Math.max(0, radiusResolver.applyAsInt(farmer));
            if (distanceSquared(farmer, x, y, z) > (double) radius * radius) continue;
            if (!regionMatches(farmer, loc)) continue;
            target = farmer;
            break;
        }
        if (target == null) return;

        ItemStack stack = item.getItemStack();
        if (stack == null || stack.getType().isAir()) return;
        if (isPlayerDrop(item) && !collectPlayerDrops()) {
            log(DebugService.Category.HANDLE_ITEM, "skipped player drop for " + target.getId());
            return;
        }
        String key = resolveKey(stack);
        if (key == null) return;
        if (!hasItemPermission(target, key)) {
            log(DebugService.Category.HANDLE_ITEM, "item permission missing for " + key);
            return;
        }
        if (!matchesModelData(key, stack)) {
            log(DebugService.Category.HANDLE_ITEM, "model-data mismatch for " + key);
            return;
        }
        int stackerAmount = hooks.stacker().map(s -> Math.max(1, s.itemAmount(stack))).orElse(1);
        long total = (long) stack.getAmount() * stackerAmount;
        long capacity = target.getLevel().capacity();
        long stored = target.totalAmount();
        long leftover = capacity - stored;
        if (leftover <= 0) {
            if (configs.main().removeDropsIfFull()) {
                event.setCancelled(true);
                item.remove();
            }
            fireStorageFull(target);
            return;
        }
        long accepted = Math.min(total, leftover);
        if (accepted <= 0) return;
        com.lbfarmer.api.event.FarmerItemCollectEvent collect =
                new com.lbfarmer.api.event.FarmerItemCollectEvent(target, key, accepted, event);
        Bukkit.getPluginManager().callEvent(collect);
        if (collect.isCancelled() || collect.getAmount() <= 0) return;
        accepted = Math.min(collect.getAmount(), leftover);
        if (accepted <= 0) return;
        target.addStock(key, accepted);
        long consumedStacks = (accepted + stackerAmount - 1) / stackerAmount;
        int remaining = stack.getAmount() - (int) Math.min(stack.getAmount(), consumedStacks);
        if (configs.main().removeRemainingDrops() && accepted < total) {
            // uxmFarm behavior: ground keeps nothing once partially collected
            event.setCancelled(true);
            item.remove();
        } else if (remaining <= 0) {
            event.setCancelled(true);
        } else {
            stack.setAmount(remaining);
            item.setItemStack(stack);
        }
        if (leftover == accepted) fireStorageFull(target);
    }

    private String resolveKey(ItemStack stack) {
        return ItemConfig.normalize(stack.getType().name());
    }

    /**
     * Per-item collection gate (Farmer-v6 itemPermission parity).
     * Enabled via config {@code permissions.item-permission-enabled}; the owner needs
     * {@code lbfarmer.item.<material>} or {@code lbfarmer.item.*}.
     */
    private boolean hasItemPermission(Farmer farmer, String key) {
        boolean enabled;
        try {
            enabled = configs.rawResource("config.yml").getBoolean("permissions.item-permission-enabled", false);
        } catch (Exception e) {
            return true;
        }
        if (!enabled) return true;
        Player owner = Bukkit.getPlayer(farmer.getOwnerId());
        if (owner == null) return true;
        String base = configs.rawResource("config.yml").getString("permissions.item-permission", "lbfarmer.item.");
        if (base == null || base.isBlank()) base = "lbfarmer.item.";
        return owner.hasPermission(base + "*") || owner.hasPermission(base + key);
    }

    private boolean matchesModelData(String key, ItemStack stack) {
        int required = -1;
        try {
            if (configs.products() != null) required = configs.products().modelData(key);
        } catch (Exception ignored) { }
        if (required < 0) return true;
        ItemMeta meta = stack.getItemMeta();
        return meta != null && meta.hasCustomModelData() && meta.getCustomModelData() == required;
    }

    private boolean isPlayerDrop(Item item) {
        Long expiry = playerDrops.get(item.getUniqueId());
        if (expiry == null) return false;
        if (System.currentTimeMillis() > expiry) {
            playerDrops.remove(item.getUniqueId());
            return false;
        }
        return true;
    }

    private boolean collectPlayerDrops() {
        try {
            return configs.rawResource("config.yml").getBoolean("farmer.collect-player-drops", true);
        } catch (Exception e) {
            return true;
        }
    }

    private void log(DebugService.Category category, String message) {
        DebugService d = debug;
        if (d != null) d.log(category, message);
    }

    private boolean regionMatches(Farmer farmer, Location location) {
        Optional<RegionHook> region = hooks.region();
        if (region.isEmpty() || !region.get().isAvailable()) return true;
        if (farmer.getRegionId().isBlank()) return false;
        return region.get().regionId(location).map(id -> id.equalsIgnoreCase(farmer.getRegionId())).orElse(false);
    }

    private void fireStorageFull(Farmer farmer) {
        long now = System.currentTimeMillis();
        if (now - farmer.getLastFullNotifiedAt() < FULL_NOTIFY_COOLDOWN_MS) return;
        farmer.setLastFullNotifiedAt(now);
        Bukkit.getPluginManager().callEvent(new FarmerStorageFullEvent(farmer));
        Player owner = Bukkit.getPlayer(farmer.getOwnerId());
        if (owner != null) owner.sendMessage(MessageUtil.prefixed(configs.lang().get("farmer.full"), Map.of()));
    }

    private double distanceSquared(Farmer farmer, double x, double y, double z) {
        double dx = farmer.getX() - x;
        double dy = farmer.getY() - y;
        double dz = farmer.getZ() - z;
        return dx * dx + dy * dy + dz * dz;
    }
}
