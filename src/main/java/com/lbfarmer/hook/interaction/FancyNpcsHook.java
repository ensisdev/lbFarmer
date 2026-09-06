package com.lbfarmer.hook.interaction;

import com.lbfarmer.hook.ReflectiveAccess;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Villager;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
/**
 * Reflective FancyNpcs bridge (API shapes mirrored from uxmFarmer's FancyNpcsHook).
 * NPC key: {@code lbfarmer-<uuid>}; lookup marker: display-name prefix + attribute scan.
 */
public final class FancyNpcsHook implements InteractionHook {
    @Override public String providerName() { return "FancyNpcs"; }

    @Override public boolean isAvailable() {
        return Bukkit.getPluginManager().isPluginEnabled("FancyNpcs")
                && ReflectiveAccess.hasClass("de.oliver.fancynpcs.api.FancyNpcsPlugin");
    }

    @Override public void create(UUID farmerId, NpcSpec spec, Location location) {
        if (!isAvailable() || farmerId == null || location == null || location.getWorld() == null) return;
        try {
            Object plugin = ReflectiveAccess.callStatic("de.oliver.fancynpcs.api.FancyNpcsPlugin",
                    "get", new Class<?>[0]);
            if (plugin == null) return;
            Object manager = ReflectiveAccess.call(plugin, "getNpcManager").orElse(null);
            Object adapter = ReflectiveAccess.call(plugin, "getNpcAdapter").orElse(null);
            Object attrManager = ReflectiveAccess.call(plugin, "getAttributeManager").orElse(null);
            if (manager == null || adapter == null) return;
            delete(farmerId);
            ClassLoader loader = getClass().getClassLoader();
            Class<?> npcDataType = Class.forName("de.oliver.fancynpcs.api.NpcData", false, loader);
            Object npcData = npcDataType.getDeclaredConstructor(String.class, UUID.class, Location.class)
                    .newInstance(NpcSpec.key(farmerId), farmerId, align(location));
            ReflectiveAccess.call(npcData, "setDisplayName",
                    spec.useName() ? spec.displayName() : "<empty>");
            EntityType type;
            try {
                type = EntityType.valueOf(spec.entityType());
            } catch (IllegalArgumentException e) {
                type = EntityType.VILLAGER;
            }
            final EntityType finalType = type;
            ReflectiveAccess.call(npcData, "setType", type);
            if (!spec.skinName().isBlank()) {
                ReflectiveAccess.call(npcData, "setSkin", spec.skinName());
            } else if (!spec.skinTexture().isBlank()) {
                Object skinData = skinData(spec.skinTexture(), spec.skinSignature());
                if (skinData != null)
                    ReflectiveAccess.call(npcData, "setSkinData", skinData);
            }
            ReflectiveAccess.call(npcData, "setGlowing", spec.glowing());
            ReflectiveAccess.call(npcData, "setScale", spec.scale());
            try {
                NamedTextColor color = NamedTextColor.NAMES.value(
                        spec.glowColor().toLowerCase(Locale.ENGLISH));
                if (color != null) ReflectiveAccess.call(npcData, "setGlowingColor", color);
            } catch (Exception ignored) { }
            Object npc = ReflectiveAccess.call(adapter, "apply", npcData).orElse(null);
            if (npc == null) return;
            ReflectiveAccess.call(manager, "registerNpc", npc);
            Object data = ReflectiveAccess.call(npc, "getData").orElse(npcData);
            ReflectiveAccess.call(data, "setType", finalType);
            if (finalType != EntityType.PLAYER) {
                ReflectiveAccess.call(data, "setShowInTab", false);
                ReflectiveAccess.call(data, "setSkinData", (Object) null);
                ReflectiveAccess.call(data, "setMirrorSkin", false);
            }
            if (finalType == EntityType.VILLAGER && attrManager != null) {
                Object professionAttr = ReflectiveAccess.call(attrManager, "getAttributeByName",
                        finalType, "profession").orElse(null);
                if (professionAttr != null) {
                    String profession = spec.profession().toLowerCase(Locale.ROOT);
                    try {
                        Villager.Profession.valueOf(spec.profession());
                        ReflectiveAccess.call(data, "addAttribute", professionAttr, profession);
                    } catch (IllegalArgumentException ignored) { }
                }
            }
            if (attrManager != null) {
                try {
                    Object babyAttr = ReflectiveAccess.call(attrManager, "getAttributeByName",
                            finalType, "baby").orElse(null);
                    if (babyAttr != null)
                        ReflectiveAccess.call(data, "addAttribute", babyAttr,
                                String.valueOf(spec.baby()).toLowerCase(Locale.ROOT));
                } catch (Exception ignored) { }
            }
            ReflectiveAccess.call(npc, "create");
            ReflectiveAccess.call(npc, "spawnForAll");
            ReflectiveAccess.call(npc, "setSaveToFile", false);
        } catch (Exception | LinkageError e) {
            Bukkit.getLogger().warning("lbFarmer FancyNpcs NPC spawn failed: " + e);
        }
    }

    @Override public void delete(UUID farmerId) {
        if (!isAvailable() || farmerId == null) return;
        try {
            Object plugin = ReflectiveAccess.callStatic("de.oliver.fancynpcs.api.FancyNpcsPlugin",
                    "get", new Class<?>[0]);
            if (plugin == null) return;
            Object manager = ReflectiveAccess.call(plugin, "getNpcManager").orElse(null);
            if (manager == null) return;
            Object npc = ReflectiveAccess.call(manager, "getNpc", NpcSpec.key(farmerId)).orElse(null);
            if (npc == null) return;
            ReflectiveAccess.call(npc, "removeForAll");
            ReflectiveAccess.call(manager, "removeNpc", npc);
        } catch (Exception | LinkageError ignored) { }
    }

    @Override public boolean exists(UUID farmerId) {
        if (!isAvailable() || farmerId == null) return false;
        try {
            Object plugin = ReflectiveAccess.callStatic("de.oliver.fancynpcs.api.FancyNpcsPlugin",
                    "get", new Class<?>[0]);
            if (plugin == null) return false;
            Object manager = ReflectiveAccess.call(plugin, "getNpcManager").orElse(null);
            if (manager == null) return false;
            return ReflectiveAccess.call(manager, "getNpc", NpcSpec.key(farmerId)).isPresent();
        } catch (Exception | LinkageError e) {
            return false;
        }
    }

    @Override public Optional<UUID> farmerIdOf(org.bukkit.entity.Entity entity) {
        return Optional.empty();
    }

    /** Resolves a FancyNPCS Npc object to our farmer id via the npc key. */
    public Optional<UUID> farmerIdOfNpc(Object npc) {
        if (npc == null) return Optional.empty();
        try {
            Object data = ReflectiveAccess.call(npc, "getData").orElse(null);
            if (data == null) return Optional.empty();
            Object name = ReflectiveAccess.call(data, "getName").orElse(null);
            if (name == null) return Optional.empty();
            String key = String.valueOf(name);
            String prefix = "lbfarmer-";
            if (!key.startsWith(prefix)) return Optional.empty();
            return Optional.of(UUID.fromString(key.substring(prefix.length())));
        } catch (Exception | LinkageError e) {
            return Optional.empty();
        }
    }

    private Object skinData(String texture, String signature) {
        try {
            ClassLoader loader = getClass().getClassLoader();
            Class<?> skinDataType = Class.forName("de.oliver.fancynpcs.api.skins.SkinData", false, loader);
            Class<?> variantType = Class.forName("de.oliver.fancynpcs.api.skins.SkinData$SkinVariant", false, loader);
            Object auto = Enum.valueOf(variantType.asSubclass(Enum.class), "AUTO");
            for (var ctor : skinDataType.getDeclaredConstructors()) {
                Class<?>[] params = ctor.getParameterTypes();
                if (params.length == 4 && params[0] == String.class && params[1] == variantType
                        && params[2] == String.class && params[3] == String.class) {
                    ctor.setAccessible(true);
                    return ctor.newInstance("", auto, texture, signature);
                }
            }
        } catch (Exception | LinkageError ignored) { }
        return null;
    }

    private static Location align(Location loc) {
        Location copy = loc.clone();
        copy.setPitch(0.0f);
        float yaw = ((copy.getYaw() % 360) + 360) % 360;
        copy.setYaw(Math.round(yaw / 45.0f) * 45.0f);
        return copy;
    }
}
