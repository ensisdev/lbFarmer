package com.lbfarmer.util;

import com.lbfarmer.config.ProductConfig;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Evaluates PAPI-backed upgrade/conversion requirements
 * (uxmFarmer PlaceholderRequirement parity).
 */
public final class RequirementEvaluator {
    private RequirementEvaluator() { }

    public record Failure(String key, String display) { }

    /** Returns the list of unmet requirements (empty = all met). */
    public static List<Failure> unmet(Player player, Map<String, ProductConfig.Requirement> requirements) {
        List<Failure> failures = new ArrayList<>();
        if (requirements == null || requirements.isEmpty()) return failures;
        for (Map.Entry<String, ProductConfig.Requirement> entry : requirements.entrySet()) {
            ProductConfig.Requirement req = entry.getValue();
            if (req == null) continue;
            String resolved = MessageUtil.applyPlaceholders(player, req.condition());
            String expected = Objects.requireNonNullElse(req.requiredOutput(), "");
            if (!resolved.trim().equals(expected.trim()))
                failures.add(new Failure(entry.getKey(), req.display()));
        }
        return failures;
    }

    public static boolean met(Player player, Map<String, ProductConfig.Requirement> requirements) {
        return unmet(player, requirements).isEmpty();
    }
}
