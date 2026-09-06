package com.lbfarmer.hook.interaction;

import com.lbfarmer.hook.ReflectiveAccess;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.UUID;

/**
 * Reflective ZNPCsPlus bridge (API shapes mirrored from uxmFarmer's ZNPCsPlusHook).
 * Clicks run {@code /lbfarmer interact <id>} as the clicking player, which opens
 * the farmer menu after the usual access check.
 */
public final class ZNPCsPlusHook implements InteractionHook {
    @Override public String providerName() { return "ZNPCsPlus"; }

    @Override public boolean isAvailable() {
        return Bukkit.getPluginManager().isPluginEnabled("ZNPCsPlus")
                && ReflectiveAccess.hasClass("lol.pyr.znpcsplus.api.NpcApiProvider");
    }

    @Override public void create(UUID farmerId, NpcSpec spec, Location location) {
        if (!isAvailable() || farmerId == null || location == null) return;
        World world = location.getWorld();
        if (world == null) return;
        try {
            Object api = ReflectiveAccess.callStatic("lol.pyr.znpcsplus.api.NpcApiProvider",
                    "get", new Class<?>[0]);
            if (api == null) return;
            delete(farmerId);
            Object typeRegistry = ReflectiveAccess.call(api, "getNpcTypeRegistry").orElse(null);
            Object registry = ReflectiveAccess.call(api, "getNpcRegistry").orElse(null);
            Object actions = ReflectiveAccess.call(api, "getActionFactory").orElse(null);
            Object props = ReflectiveAccess.call(api, "getPropertyRegistry").orElse(null);
            Object skins = ReflectiveAccess.call(api, "getSkinDescriptorFactory").orElse(null);
            if (typeRegistry == null || registry == null || actions == null) return;
            Object playerType = ReflectiveAccess.call(typeRegistry, "getByName", "player").orElse(null);
            if (playerType == null) return;
            Object npcLocation = npcLocation(location);
            if (npcLocation == null) return;
            Object entry = ReflectiveAccess.call(registry, "create",
                    farmerId.toString(), world, playerType, npcLocation).orElse(null);
            if (entry == null) return;
            Object npc = ReflectiveAccess.call(entry, "getNpc").orElse(null);
            if (npc == null) return;
            if (skins != null && props != null) {
                Object skinProp = ReflectiveAccess.call(props, "getByName", "skin").orElse(null);
                Object descriptor = skinDescriptor(skins, spec);
                if (skinProp != null && descriptor != null)
                    ReflectiveAccess.call(npc, "setProperty", skinProp, descriptor);
                if (spec.glowing()) {
                    Object glowProp = ReflectiveAccess.call(props, "getByName", "glow").orElse(null);
                    Object color = namedColor(spec.glowColor());
                    if (glowProp != null && color != null)
                        ReflectiveAccess.call(npc, "setProperty", glowProp, color);
                }
            }
            Object click = interactionAction(actions, "lbfarmer interact " + farmerId);
            if (click != null) ReflectiveAccess.call(npc, "addAction", click);
            ReflectiveAccess.call(entry, "setProcessed", true);
            if (spec.useName()) {
                Object hologram = ReflectiveAccess.call(npc, "getHologram").orElse(null);
                if (hologram != null) ReflectiveAccess.call(hologram, "addLine", spec.displayName());
            }
            ReflectiveAccess.call(entry, "setSave", false);
            ReflectiveAccess.call(entry, "setAllowCommandModification", true);
            ReflectiveAccess.call(entry, "enableEverything");
        } catch (Exception | LinkageError e) {
            Bukkit.getLogger().warning("lbFarmer ZNPCsPlus NPC spawn failed: " + e);
        }
    }

    @Override public void delete(UUID farmerId) {
        if (!isAvailable() || farmerId == null) return;
        try {
            Object api = ReflectiveAccess.callStatic("lol.pyr.znpcsplus.api.NpcApiProvider",
                    "get", new Class<?>[0]);
            if (api == null) return;
            Object registry = ReflectiveAccess.call(api, "getNpcRegistry").orElse(null);
            if (registry == null) return;
            Object entry = ReflectiveAccess.call(registry, "getById", farmerId.toString()).orElse(null);
            if (entry == null) return;
            Object id = ReflectiveAccess.call(entry, "getId").orElse(farmerId.toString());
            ReflectiveAccess.call(registry, "delete", id);
        } catch (Exception | LinkageError ignored) { }
    }

    @Override public boolean exists(UUID farmerId) {
        if (!isAvailable() || farmerId == null) return false;
        try {
            Object api = ReflectiveAccess.callStatic("lol.pyr.znpcsplus.api.NpcApiProvider",
                    "get", new Class<?>[0]);
            if (api == null) return false;
            Object registry = ReflectiveAccess.call(api, "getNpcRegistry").orElse(null);
            if (registry == null) return false;
            return ReflectiveAccess.call(registry, "getById", farmerId.toString()).isPresent();
        } catch (Exception | LinkageError e) {
            return false;
        }
    }

    private Object npcLocation(Location location) {
        try {
            Class<?> type = Class.forName("lol.pyr.znpcsplus.util.NpcLocation", false, getClass().getClassLoader());
            for (var ctor : type.getDeclaredConstructors()) {
                Class<?>[] params = ctor.getParameterTypes();
                if (params.length == 5 && params[0] == double.class && params[3] == float.class) {
                    ctor.setAccessible(true);
                    return ctor.newInstance(location.getX(), location.getY(), location.getZ(),
                            location.getYaw(), location.getPitch());
                }
            }
        } catch (Exception | LinkageError ignored) { }
        return null;
    }

    private Object skinDescriptor(Object factory, NpcSpec spec) {
        try {
            if (!spec.skinName().isBlank())
                return ReflectiveAccess.call(factory, "createStaticDescriptor", spec.skinName())
                        .orElse(null);
            if (!spec.skinTexture().isBlank())
                return ReflectiveAccess.call(factory, "createStaticDescriptor",
                        spec.skinTexture(), spec.skinSignature()).orElse(null);
        } catch (Exception | LinkageError ignored) { }
        return null;
    }

    private Object namedColor(String color) {
        try {
            Class<?> type = Class.forName("lol.pyr.znpcsplus.util.NamedColor", false, getClass().getClassLoader());
            return Enum.valueOf(type.asSubclass(Enum.class), color.toUpperCase(java.util.Locale.ROOT));
        } catch (Exception | LinkageError e) {
            return null;
        }
    }

    private Object interactionAction(Object factory, String command) {
        try {
            Class<?> type = Class.forName("lol.pyr.znpcsplus.api.interaction.InteractionType",
                    false, getClass().getClassLoader());
            Object anyClick = Enum.valueOf(type.asSubclass(Enum.class), "ANY_CLICK");
            return ReflectiveAccess.call(factory, "createPlayerCommandAction",
                    command, anyClick, 3L, 0L).orElse(null);
        } catch (Exception | LinkageError e) {
            return null;
        }
    }
}
