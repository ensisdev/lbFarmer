package com.lbfarmer.listener;

import com.lbfarmer.config.ConfigManager;
import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.farmer.FarmerManager;
import com.lbfarmer.hook.HookManager;
import com.lbfarmer.util.DebugService;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;

import java.util.UUID;

/** Collects XP from dead entities into nearby farmers with xpcollector enabled. */
public final class XpCollectListener implements Listener {
    private final FarmerManager farmers;
    private final ConfigManager configs;
    private final HookManager hooks;
    private final DebugService debug;

    public XpCollectListener(FarmerManager farmers, ConfigManager configs, HookManager hooks, DebugService debug) {
        this.farmers = farmers;
        this.configs = configs;
        this.hooks = hooks;
        this.debug = debug;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDeath(EntityDeathEvent event) {
        int dropped = event.getDroppedExp();
        if (dropped <= 0) return;
        Location loc = event.getEntity().getLocation();
        if (loc.getWorld() == null) return;
        UUID worldUid = loc.getWorld().getUID();
        int radius = Math.max(0, configs.main().collectRadius());
        int chunkRadius = (radius + 15) / 16 + 1;
        for (Farmer farmer : farmers.farmersNearChunk(worldUid, loc.getBlockX() >> 4, loc.getBlockZ() >> 4, chunkRadius)) {
            if (!farmer.isCollecting() || !farmer.hasModule("xpcollector")) continue;
            double dx = farmer.getX() - loc.getX();
            double dy = farmer.getY() - loc.getY();
            double dz = farmer.getZ() - loc.getZ();
            if (dx * dx + dy * dy + dz * dz > (double) radius * radius) continue;
            int multiplier = hooks.stacker().map(s -> Math.max(1, s.entityAmount(event.getEntity()))).orElse(1);
            farmer.addStoredXp(dropped * (double) multiplier);
            event.setDroppedExp(0);
            debug.log(DebugService.Category.XP_COLLECTOR, "collected " + dropped * multiplier + " xp for " + farmer.getId());
            return;
        }
    }
}
