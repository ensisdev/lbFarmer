package com.lbfarmer.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Per-product catalogue ported from uxmFarmer's {@code collected-materials.yml}.
 * Each material has a base unit price, optional tax override, optional
 * model-data filter and per-product upgrade levels with capacity curves.
 */
public final class ProductConfig {
    public record ProductLevel(int level, double price, double unitPrice, double taxPrice,
                               long capacity, List<String> playerCommands,
                               List<String> consoleCommands,
                               Map<String, Requirement> requirements) {}

    public record Requirement(String display, String condition, String requiredOutput) {}

    public record Product(String key, boolean sellable, double unitPrice, double taxPrice,
                          int modelData, Map<Integer, ProductLevel> levels) {
        public ProductLevel level(int lvl) { return levels.get(lvl); }
        public int maxLevel() { return levels.isEmpty() ? 0 : levels.keySet().stream().mapToInt(i -> i).max().orElse(0); }
    }

    private final Map<String, Product> products;
    private final Map<Integer, ProductLevel> defaultLevels;

    public ProductConfig(FileConfiguration collected, FileConfiguration defaults) {
        Objects.requireNonNull(collected);
        Map<String, Product> parsed = new TreeMap<>();
        ConfigurationSection root = collected.getConfigurationSection("collected-materials");
        if (root != null) for (String key : root.getKeys(false)) {
            String base = "collected-materials." + key + ".";
            boolean sellable = collected.getBoolean(base + "sellable", true);
            double unitPrice = Math.max(0, collected.getDouble(base + "unit-price", 0));
            double taxPrice = Math.max(0, collected.getDouble(base + "tax-price", 0));
            int modelData = collected.getInt(base + "model-data", -1);
            Map<Integer, ProductLevel> levels = new TreeMap<>();
            ConfigurationSection lv = collected.getConfigurationSection(base + "levels");
            if (lv != null) for (String lk : lv.getKeys(false)) {
                int n;
                try { n = Integer.parseInt(lk); } catch (NumberFormatException e) { continue; }
                String p = base + "levels." + lk + ".";
                levels.put(n, new ProductLevel(n,
                        Math.max(0, collected.getDouble(p + "price", 0)),
                        Math.max(0, collected.getDouble(p + "unit-price", unitPrice)),
                        Math.max(0, collected.getDouble(p + "tax-price", taxPrice)),
                        Math.max(0, collected.getLong(p + "capacity", 0)),
                        List.copyOf(collected.getStringList(p + "player-commands")),
                        List.copyOf(collected.getStringList(p + "console-commands")),
                        readRequirements(collected, p + "requirements")));
            }
            parsed.put(normalize(key), new Product(normalize(key), sellable, unitPrice, taxPrice, modelData, Map.copyOf(levels)));
        }
        products = Map.copyOf(parsed);
        Map<Integer, ProductLevel> def = new TreeMap<>();
        ConfigurationSection dr = defaults == null ? null : defaults.getConfigurationSection("default-levels");
        if (dr != null) for (String lk : dr.getKeys(false)) {
            int n;
            try { n = Integer.parseInt(lk); } catch (NumberFormatException e) { continue; }
            String p = "default-levels." + lk + ".";
            def.put(n, new ProductLevel(n, Math.max(0, defaults.getDouble(p + "price", 0)), 0, 0,
                    Math.max(0, defaults.getLong(p + "capacity", 0)), List.of(), List.of(), Map.of()));
        }
        defaultLevels = Map.copyOf(def);
    }

    private static Map<String, Requirement> readRequirements(FileConfiguration c, String path) {
        ConfigurationSection s = c.getConfigurationSection(path);
        if (s == null) return Map.of();
        Map<String, Requirement> out = new LinkedHashMap<>();
        for (String k : s.getKeys(false)) {
            String p = path + "." + k + ".";
            out.put(k, new Requirement(c.getString(p + "display", ""),
                    c.getString(p + "condition", ""), c.getString(p + "required-output", "")));
        }
        return Collections.unmodifiableMap(out);
    }

    public Product product(String key) {
        if (key == null) return null;
        return products.get(normalize(key));
    }

    public Map<String, Product> all() { return products; }

    /** Fallback level curve for products without their own levels. */
    public ProductLevel defaultLevel(int level) { return defaultLevels.get(level); }

    public double unitPrice(String key, int productLevel, double fallback) {
        Product p = product(key);
        if (p == null) return fallback;
        ProductLevel l = p.level(productLevel);
        if (l != null && l.unitPrice() > 0) return l.unitPrice();
        if (p.unitPrice() > 0) return p.unitPrice();
        return fallback;
    }

    public long capacity(String key, int productLevel, long fallback) {
        Product p = product(key);
        if (p != null) {
            ProductLevel l = p.level(productLevel);
            if (l != null && l.capacity() > 0) return l.capacity();
        }
        ProductLevel d = defaultLevels.get(productLevel);
        if (d != null && d.capacity() > 0) return d.capacity();
        return fallback;
    }

    public boolean sellable(String key) {
        Product p = product(key);
        return p != null && p.sellable();
    }

    public int modelData(String key) {
        Product p = product(key);
        return p == null ? -1 : p.modelData();
    }

    public List<String> upgradeCommands(String key, int targetLevel, boolean console) {
        Product p = product(key);
        if (p == null) return List.of();
        ProductLevel l = p.level(targetLevel);
        if (l == null) return List.of();
        return new ArrayList<>(console ? l.consoleCommands() : l.playerCommands());
    }

    public static String normalize(String key) {
        String r = Objects.requireNonNull(key).trim().toLowerCase(Locale.ROOT);
        if (r.isEmpty()) throw new IllegalArgumentException("empty product key");
        return r;
    }
}
