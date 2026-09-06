package com.lbfarmer.util;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.logging.Logger;

/** Category-gated debug logging ported from uxmFarmer's debug system. */
public final class DebugService {
    public enum Category { NONE, ALL, AUTO_KILL, AUTO_SELL, AUTO_HARVEST, XP_COLLECTOR, HANDLE_ITEM, GENERAL }

    private final boolean enabled;
    private final Set<Category> categories = new HashSet<>();
    private final Logger logger;

    public DebugService(FileConfiguration config, Logger logger) {
        this.logger = logger;
        enabled = config.getBoolean("debug", false);
        for (String raw : config.getStringList("debug-categories")) {
            try { categories.add(Category.valueOf(raw.toUpperCase(Locale.ROOT))); }
            catch (IllegalArgumentException ignored) { }
        }
        if (categories.isEmpty()) categories.add(Category.NONE);
    }

    public void log(Category category, String message) {
        if (!enabled || category == Category.NONE) return;
        if (categories.contains(Category.ALL) || categories.contains(category))
            logger.info("[lbFarmer-debug][" + category + "] " + message);
    }
}
