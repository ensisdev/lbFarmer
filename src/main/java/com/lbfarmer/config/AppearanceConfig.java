package com.lbfarmer.config;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/** Validated view of npc.yml (ported from uxmFarmer). */
public final class AppearanceConfig {
    private final String name;
    private final boolean useName;
    private final String defaultType;
    private final boolean defaultBaby;
    private final String defaultProfession;
    private final boolean defaultGlowing;
    private final String defaultGlowColor;
    private final double scale;
    private final Map<String, Double> entityScales;

    public AppearanceConfig(FileConfiguration c) {
        Objects.requireNonNull(c);
        name = c.getString("name", "&b&lFarmer");
        useName = c.getBoolean("use-name", false);
        defaultType = c.getString("default-type", "VILLAGER").toUpperCase(Locale.ROOT);
        defaultBaby = c.getBoolean("default-baby", false);
        defaultProfession = c.getString("default-villager-profession", "FARMER").toUpperCase(Locale.ROOT);
        defaultGlowing = c.getBoolean("default-glowing", false);
        defaultGlowColor = c.getString("default-glowing-color", "BLUE").toUpperCase(Locale.ROOT);
        scale = c.getDouble("scale", 1.0);
        Map<String, Double> scales = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        if (c.getConfigurationSection("entity-specific-scales") != null)
            for (String k : c.getConfigurationSection("entity-specific-scales").getKeys(false))
                scales.put(k.toUpperCase(Locale.ROOT), c.getDouble("entity-specific-scales." + k, scale));
        entityScales = Map.copyOf(scales);
    }

    public String name() { return name; }
    public boolean useName() { return useName; }
    public String defaultType() { return defaultType; }
    public boolean defaultBaby() { return defaultBaby; }
    public String defaultProfession() { return defaultProfession; }
    public boolean defaultGlowing() { return defaultGlowing; }
    public String defaultGlowColor() { return defaultGlowColor; }
    public double scaleFor(String entityType) {
        if (entityType == null) return scale;
        return entityScales.getOrDefault(entityType.toUpperCase(Locale.ROOT), scale);
    }
}
