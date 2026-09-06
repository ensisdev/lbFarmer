package com.lbfarmer.hook.interaction;

import java.util.Locale;
import java.util.Objects;

/** Visual NPC specification resolved from a farmer plus npc.yml defaults. */
public record NpcSpec(String displayName, String entityType, boolean baby, String profession,
                      boolean glowing, String glowColor, String skinName,
                      String skinTexture, String skinSignature, float scale, boolean useName) {
    public NpcSpec {
        displayName = Objects.requireNonNullElse(displayName, "Farmer");
        entityType = validateEntity(entityType);
        profession = Objects.requireNonNullElse(profession, "FARMER").toUpperCase(Locale.ROOT);
        glowColor = Objects.requireNonNullElse(glowColor, "BLUE").toUpperCase(Locale.ROOT);
        skinName = Objects.requireNonNullElse(skinName, "");
        skinTexture = Objects.requireNonNullElse(skinTexture, "");
        skinSignature = Objects.requireNonNullElse(skinSignature, "");
        if (scale <= 0) scale = 1.0f;
    }

    private static String validateEntity(String raw) {
        if (raw == null || raw.isBlank()) return "VILLAGER";
        String upper = raw.trim().toUpperCase(Locale.ROOT);
        try {
            org.bukkit.entity.EntityType.valueOf(upper);
            return upper;
        } catch (IllegalArgumentException e) {
            return "VILLAGER";
        }
    }

    /** Stable per-farmer NPC key shared by every provider. */
    public static String key(java.util.UUID farmerId) {
        return "lbfarmer-" + farmerId;
    }
}
