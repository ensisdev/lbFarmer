package com.lbfarmer.listener;

import com.lbfarmer.config.ConfigManager;
import com.lbfarmer.config.ItemConfig;
import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.farmer.FarmerManager;
import com.lbfarmer.util.DebugService;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Ageable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockGrowEvent;
import org.bukkit.event.block.BlockSpreadEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Growth interception ported from uxmFarmer's FarmListener.
 * Auto-harvests mature crops into the owning farmer and optionally
 * cancels growth when the product storage is full.
 */
public final class FarmGrowthListener implements Listener {
    private static final List<BlockFace> PISTON_FACES = List.of(
            BlockFace.UP, BlockFace.DOWN, BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST);

    private final FarmerManager farmers;
    private final ConfigManager configs;
    private final DebugService debug;

    public FarmGrowthListener(FarmerManager farmers, ConfigManager configs, DebugService debug) {
        this.farmers = farmers;
        this.configs = configs;
        this.debug = debug;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onGrow(BlockGrowEvent event) { handle(event.getBlock(), event); }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onSpread(BlockSpreadEvent event) { handle(event.getBlock(), event); }

    private void handle(Block block, org.bukkit.event.Cancellable event) {
        if (block == null) return;
        Material type = block.getType();
        if (!isHarvestItem(type)) return;
        Location loc = block.getLocation();
        World world = loc.getWorld();
        if (world == null) return;
        UUID worldUid = world.getUID();
        int radius = Math.max(0, configs.main().collectRadius());
        int chunkRadius = (radius + 15) / 16 + 1;
        Farmer owner = null;
        for (Farmer farmer : farmers.farmersNearChunk(worldUid, loc.getBlockX() >> 4, loc.getBlockZ() >> 4, chunkRadius)) {
            if (!farmer.isCollecting() || !farmer.hasModule("autoharvest")) continue;
            double dx = farmer.getX() - (loc.getBlockX() + 0.5);
            double dy = farmer.getY() - loc.getBlockY();
            double dz = farmer.getZ() - (loc.getBlockZ() + 0.5);
            if (dx * dx + dy * dy + dz * dz > (double) radius * radius) continue;
            owner = farmer;
            break;
        }
        if (owner == null) return;
        long capacity = owner.getLevel().capacity();
        if (owner.totalAmount() >= capacity) {
            if (configs.main().disableGrowingIfFull()) event.setCancelled(true);
            debug.log(DebugService.Category.AUTO_HARVEST, "growth cancelled, storage full for " + owner.getId());
            return;
        }
        if (!(block.getBlockData() instanceof Ageable ageable)) return;
        if (ageable.getAge() < ageable.getMaximumAge()) return;
        if (requiresPiston(type) && hasPiston(block)) return;
        Collection<ItemStack> drops = block.getDrops();
        if (drops.isEmpty()) return;
        for (ItemStack drop : drops) {
            long leftover = capacity - owner.totalAmount();
            if (leftover <= 0) break;
            long accepted = Math.min(drop.getAmount(), leftover);
            if (accepted > 0) owner.addStock(ItemConfig.normalize(drop.getType().name()), accepted);
        }
        ageable.setAge(0);
        block.setBlockData(ageable, false);
        event.setCancelled(true);
        debug.log(DebugService.Category.AUTO_HARVEST, "auto-harvested " + type + " for " + owner.getId());
    }

    private boolean isHarvestItem(Material type) {
        try {
            List<String> items = configs.moduleRaw("autoharvest").getStringList("items");
            if (!items.isEmpty()) {
                for (String raw : items) if (type.name().equalsIgnoreCase(raw)) return true;
                return false;
            }
        } catch (Exception ignored) { }
        return type == Material.WHEAT || type == Material.CARROTS || type == Material.POTATOES
                || type == Material.BEETROOTS || type == Material.NETHER_WART
                || type == Material.SWEET_BERRY_BUSH || type == Material.COCOA;
    }

    private boolean requiresPiston(Material type) {
        try {
            if (!configs.moduleRaw("autoharvest").getBoolean("required-piston", false)) return false;
            return configs.moduleRaw("autoharvest").getStringList("piston-check-items")
                    .stream().anyMatch(raw -> type.name().equalsIgnoreCase(raw));
        } catch (Exception e) { return false; }
    }

    private boolean hasPiston(Block block) {
        for (BlockFace face : PISTON_FACES)
            if (block.getRelative(face).getType() == Material.PISTON
                    || block.getRelative(face).getType() == Material.STICKY_PISTON) return true;
        return false;
    }
}
