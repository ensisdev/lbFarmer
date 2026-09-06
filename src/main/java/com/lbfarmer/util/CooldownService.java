package com.lbfarmer.util;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Per-action cooldowns ported from uxmFarmer's cooldowns section + CooldownProvider. */
public final class CooldownService {
    private final Map<String, Long> cooldownSeconds;
    private final Map<String, Long> lastUse = new ConcurrentHashMap<>();

    public CooldownService(FileConfiguration config) {
        cooldownSeconds = Map.of(
                "move", Math.max(0, config.getLong("cooldowns.move-cooldown", 180)),
                "sell-all", Math.max(0, config.getLong("cooldowns.sell-all-cooldown", 120)),
                "sell-xp", Math.max(0, config.getLong("cooldowns.sell-xp-cooldown", 120)),
                "glow", Math.max(0, config.getLong("cooldowns.change-glowing-cooldown", 120)),
                "entity", Math.max(0, config.getLong("cooldowns.change-entity-cooldown", 120)),
                "profession", Math.max(0, config.getLong("cooldowns.change-profession-cooldown", 120)),
                "return", Math.max(0, config.getLong("cooldowns.return-cooldown", 120)));
    }

    /** Remaining seconds, or 0 when usable. */
    public long remaining(UUID player, String action) {
        Long last = lastUse.get(key(player, action));
        if (last == null) return 0;
        long cd = cooldownSeconds.getOrDefault(action, 0L);
        long elapsed = (System.currentTimeMillis() - last) / 1000L;
        return Math.max(0, cd - elapsed);
    }

    public boolean tryUse(UUID player, String action) {
        if (remaining(player, action) > 0) return false;
        lastUse.put(key(player, action), System.currentTimeMillis());
        return true;
    }

    public void clear(UUID player, String action) { lastUse.remove(key(player, action)); }

    private static String key(UUID player, String action) { return player + ":" + action; }
}
