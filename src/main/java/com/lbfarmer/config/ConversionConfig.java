package com.lbfarmer.config;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Craft-style stock conversions ported from uxmFarmer's conversions.yml.
 * Each conversion consumes stock stacks (plus an optional fee) and produces
 * new stock, with PAPI placeholder requirements and a per-player cooldown.
 */
public final class ConversionConfig {
    public record StackReq(int amount, String material) { }

    public record Conversion(String id, String material, int modelData, String name,
                             List<String> lore, int slot, String type, double price,
                             boolean staticPrice, List<StackReq> inputs,
                             Map<String, Requirement> placeholders, List<String> playerCommands,
                             List<String> consoleCommands, List<StackReq> outputs,
                             List<String> messages, double money, int cooldownSeconds) { }

    public record Requirement(String display, String condition, String requiredOutput) { }

    private final Map<String, Conversion> conversions;

    public ConversionConfig(FileConfiguration c) {
        Objects.requireNonNull(c);
        Map<String, Conversion> parsed = new LinkedHashMap<>();
        for (String id : c.getKeys(false)) {
            String base = id + ".";
            List<StackReq> inputs = stacks(c.getStringList(base + "requirements.products"));
            List<StackReq> outputs = stacks(c.getStringList(base + "converts-to.products"));
            if (inputs.isEmpty() || outputs.isEmpty()) continue;
            Map<String, Requirement> placeholders = new LinkedHashMap<>();
            if (c.getConfigurationSection(base + "requirements.placeholders") != null)
                for (String key : c.getConfigurationSection(base + "requirements.placeholders").getKeys(false)) {
                    String p = base + "requirements.placeholders." + key + ".";
                    placeholders.put(key, new Requirement(c.getString(p + "display", ""),
                            c.getString(p + "condition", ""), c.getString(p + "required-output", "")));
                }
            String type = c.getString(base + "conversion-type", "BOTH").toUpperCase(java.util.Locale.ROOT);
            if (!type.equals("SINGLE") && !type.equals("ALL")) type = "BOTH";
            parsed.put(id, new Conversion(id,
                    c.getString(base + "item.material", "PAPER"),
                    c.getInt(base + "item.model-data", 0),
                    c.getString(base + "item.display-name", id),
                    List.copyOf(c.getStringList(base + "item.lore")),
                    c.getInt(base + "slot", 0), type,
                    Math.max(0, c.getDouble(base + "requirements.price", 0)),
                    c.getBoolean(base + "requirements.static-price", false),
                    List.copyOf(inputs), Map.copyOf(placeholders),
                    List.copyOf(c.getStringList(base + "converts-to.player-commands")),
                    List.copyOf(c.getStringList(base + "converts-to.console-commands")),
                    List.copyOf(outputs),
                    List.copyOf(c.getStringList(base + "converts-to.messages")),
                    c.getDouble(base + "converts-to.money", 0),
                    Math.max(0, c.getInt(base + "cooldown", 0))));
        }
        conversions = Map.copyOf(parsed);
    }

    private static List<StackReq> stacks(List<String> raw) {
        List<StackReq> out = new ArrayList<>();
        if (raw == null) return out;
        for (String entry : raw) {
            if (entry == null) continue;
            String[] parts = entry.split(":", 2);
            if (parts.length != 2) continue;
            try {
                int amount = Integer.parseInt(parts[0].trim());
                String material = ItemConfig.normalize(parts[1]);
                if (amount > 0) out.add(new StackReq(amount, material));
            } catch (IllegalArgumentException ignored) { }
        }
        return out;
    }

    public Map<String, Conversion> all() { return conversions; }
    public Conversion get(String id) { return id == null ? null : conversions.get(id); }
}
