package com.lbfarmer.config;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/** Validated view of hologram.yml (ported from uxmFarmer). */
public final class HologramConfig {
    private final boolean enabled;
    private final boolean seeThrough;
    private final boolean shadow;
    private final int opacity;
    private final int background;
    private final int brightness;
    private final int viewRange;
    private final double height;
    private final double[] scale;
    private final double[] translation;
    private final String billboard;
    private final String alignment;
    private final List<String> content;
    private final Map<String, Double> entityHeight;

    public HologramConfig(FileConfiguration c) {
        Objects.requireNonNull(c);
        enabled = c.getBoolean("enabled", true);
        seeThrough = c.getBoolean("see-through-blocks", false);
        shadow = c.getBoolean("shadow", true);
        opacity = Math.min(255, Math.max(0, c.getInt("text-opacity", 210)));
        background = c.getInt("background-color", 1073741824);
        brightness = Math.max(0, c.getInt("brightness", 8));
        viewRange = Math.max(1, c.getInt("view-range", 30));
        height = c.getDouble("height", 2.2);
        scale = parseTriple(c.getString("scale", "1.0, 1.0, 1.0"));
        translation = parseTriple(c.getString("translation", "0.0, 0.0, 0.0"));
        billboard = c.getString("billboard", "CENTER").toUpperCase(Locale.ROOT);
        alignment = c.getString("text-alignment", "CENTER").toUpperCase(Locale.ROOT);
        content = List.copyOf(c.getStringList("content"));
        Map<String, Double> heights = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        if (c.getConfigurationSection("entity-specific-height") != null)
            for (String k : c.getConfigurationSection("entity-specific-height").getKeys(false))
                heights.put(k.toUpperCase(Locale.ROOT), c.getDouble("entity-specific-height." + k, height));
        entityHeight = Map.copyOf(heights);
    }

    private static double[] parseTriple(String raw) {
        double[] out = {1, 1, 1};
        try {
            String[] parts = raw.split(",");
            for (int i = 0; i < Math.min(3, parts.length); i++) out[i] = Double.parseDouble(parts[i].trim());
        } catch (Exception ignored) { }
        return out;
    }

    public boolean enabled() { return enabled; }
    public boolean seeThrough() { return seeThrough; }
    public boolean shadow() { return shadow; }
    public int opacity() { return opacity; }
    public int background() { return background; }
    public int brightness() { return brightness; }
    public int viewRange() { return viewRange; }
    public double height() { return height; }
    public double heightFor(String entityType) {
        if (entityType == null) return height;
        return entityHeight.getOrDefault(entityType.toUpperCase(Locale.ROOT), height);
    }
    public double[] scale() { return scale.clone(); }
    public double[] translation() { return translation.clone(); }
    public String billboard() { return billboard; }
    public String alignment() { return alignment; }
    public List<String> content() { return new ArrayList<>(content); }
}
