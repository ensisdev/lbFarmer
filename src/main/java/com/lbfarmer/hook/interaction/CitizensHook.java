package com.lbfarmer.hook.interaction;

import com.lbfarmer.hook.ReflectiveAccess;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Villager;

import java.util.Optional;
import java.util.UUID;

/**
 * Reflective Citizens bridge (API shapes mirrored from uxmFarmer's CitizensHook).
 * Uses a dedicated named registry so our NPCs never touch the server default.
 */
public final class CitizensHook implements InteractionHook {
    private static final String REGISTRY = "lbFarmer";
    private static final String FARMER_KEY = "farmer-id";

    @Override public String providerName() { return "Citizens"; }

    @Override public boolean isAvailable() {
        return Bukkit.getPluginManager().isPluginEnabled("Citizens")
                && ReflectiveAccess.hasClass("net.citizensnpcs.api.CitizensAPI");
    }

    @Override public void create(UUID farmerId, NpcSpec spec, Location location) {
        if (!isAvailable() || farmerId == null || location == null || location.getWorld() == null) return;
        try {
            Object registry = ensureRegistry();
            if (registry == null) return;
            delete(farmerId);
            Object npc = ReflectiveAccess.call(registry, "createNPC",
                    new Class<?>[]{EntityType.class, String.class}, EntityType.PLAYER, spec.displayName());
            if (npc == null) return;
            setSkin(npc, spec);
            setGlow(npc, spec);
            ReflectiveAccess.call(npc, "data").ifPresent(data -> {
                try {
                    ReflectiveAccess.call(data, "setPersistent", new Class<?>[]{String.class, Object.class},
                            FARMER_KEY, farmerId.toString());
                    Object glowingKey = glowingMetadataKey();
                    if (glowingKey != null)
                        ReflectiveAccess.call(data, "setPersistent", new Class<?>[]{Object.class, Object.class},
                                glowingKey, spec.glowing());
                } catch (Exception ignored) { }
            });
            ReflectiveAccess.call(npc, "removeTrait", new Class<?>[]{Class.class},
                    Class.forName("net.citizensnpcs.trait.CommandTrait", false, getClass().getClassLoader()));
            ReflectiveAccess.call(npc, "spawn", new Class<?>[]{Location.class}, align(location));
            EntityType target;
            try {
                target = EntityType.valueOf(spec.entityType());
            } catch (IllegalArgumentException e) {
                target = EntityType.VILLAGER;
            }
            ReflectiveAccess.call(npc, "setBukkitEntityType", new Class<?>[]{EntityType.class}, target);
            Object entity = ReflectiveAccess.call(npc, "getEntity").orElse(null);
            if (entity instanceof LivingEntity living) applyScale(living, spec.scale());
            if (entity instanceof Villager && target == EntityType.VILLAGER) applyProfession(npc, spec.profession());
            try {
                ReflectiveAccess.call(npc, "setAlwaysUseNameHologram", new Class<?>[]{boolean.class}, spec.useName());
            } catch (Exception ignored) { }
        } catch (Exception | LinkageError e) {
            Bukkit.getLogger().warning("lbFarmer Citizens NPC spawn failed: " + e);
        }
    }

    @Override public void delete(UUID farmerId) {
        if (!isAvailable() || farmerId == null) return;
        try {
            Object registry = namedRegistry();
            if (registry == null) return;
            for (Object npc : iterable(registry)) {
                if (farmerId.toString().equals(npcFarmerId(npc))) {
                    ReflectiveAccess.call(registry, "deregister", new Class<?>[]{Class.forName(
                            "net.citizensnpcs.api.npc.NPC", false, getClass().getClassLoader())}, npc);
                    return;
                }
            }
        } catch (Exception | LinkageError ignored) { }
    }

    @Override public boolean exists(UUID farmerId) {
        if (!isAvailable() || farmerId == null) return false;
        try {
            Object registry = namedRegistry();
            if (registry == null) return false;
            for (Object npc : iterable(registry)) {
                if (farmerId.toString().equals(npcFarmerId(npc))) return true;
            }
        } catch (Exception | LinkageError ignored) { }
        return false;
    }

    @Override public Optional<UUID> farmerIdOf(Entity entity) {
        if (!isAvailable() || entity == null || !entity.hasMetadata("NPC")) return Optional.empty();
        try {
            Object api = Class.forName("net.citizensnpcs.api.CitizensAPI", false, getClass().getClassLoader());
            Object registry = ReflectiveAccess.callStatic("net.citizensnpcs.api.CitizensAPI",
                    "getNPCRegistry", new Class<?>[0]);
            if (registry == null) return Optional.empty();
            Object npc = ReflectiveAccess.call(registry, "getNPC",
                    new Class<?>[]{Entity.class}, entity);
            if (npc == null) return Optional.empty();
            String id = npcFarmerId(npc);
            return id == null ? Optional.empty() : Optional.of(UUID.fromString(id));
        } catch (Exception | LinkageError e) {
            return Optional.empty();
        }
    }

    private Object ensureRegistry() throws Exception {
        Object registry = namedRegistry();
        if (registry != null) return registry;
        ClassLoader loader = getClass().getClassLoader();
        Class<?> storeType = Class.forName("net.citizensnpcs.api.npc.MemoryNPCDataStore", false, loader);
        Object store = storeType.getDeclaredConstructor().newInstance();
        ReflectiveAccess.callStatic("net.citizensnpcs.api.CitizensAPI", "createNamedNPCRegistry",
                new Class<?>[]{String.class, Class.forName("net.citizensnpcs.api.npc.NPCDataStore", false, loader)},
                REGISTRY, store);
        return namedRegistry();
    }

    private Object namedRegistry() {
        try {
            return ReflectiveAccess.callStatic("net.citizensnpcs.api.CitizensAPI", "getNamedNPCRegistry",
                    new Class<?>[]{String.class}, REGISTRY);
        } catch (Exception | LinkageError e) {
            return null;
        }
    }

    private Iterable<Object> iterable(Object registry) {
        if (registry instanceof Iterable<?> it) {
            java.util.List<Object> out = new java.util.ArrayList<>();
            for (Object o : it) out.add(o);
            return out;
        }
        return java.util.List.of();
    }

    private String npcFarmerId(Object npc) {
        try {
            Object data = ReflectiveAccess.call(npc, "data", new Class<?>[0]).orElse(null);
            if (data == null) return null;
            Object value = ReflectiveAccess.call(data, "get", new Class<?>[]{String.class}, FARMER_KEY);
            return value == null ? null : String.valueOf(value);
        } catch (Exception | LinkageError e) {
            return null;
        }
    }

    private void setSkin(Object npc, NpcSpec spec) {
        try {
            ClassLoader loader = getClass().getClassLoader();
            Class<?> skinTrait = Class.forName("net.citizensnpcs.trait.SkinTrait", false, loader);
            Object trait = ReflectiveAccess.call(npc, "getOrAddTrait", skinTrait).orElse(null);
            if (trait == null) return;
            if (!spec.skinName().isBlank()) {
                ReflectiveAccess.call(trait, "setSkinName", new Class<?>[]{String.class, boolean.class},
                        spec.skinName(), true);
            } else if (!spec.skinTexture().isBlank()) {
                ReflectiveAccess.call(trait, "setSkinPersistent",
                        new Class<?>[]{String.class, String.class, String.class},
                        "lbfarmer", spec.skinSignature(), spec.skinTexture());
            }
        } catch (Exception | LinkageError ignored) { }
    }

    private void setGlow(Object npc, NpcSpec spec) {
        try {
            ClassLoader loader = getClass().getClassLoader();
            Class<?> scoreboardTrait = Class.forName("net.citizensnpcs.trait.ScoreboardTrait", false, loader);
            Object trait = ReflectiveAccess.call(npc, "getOrAddTrait", scoreboardTrait).orElse(null);
            if (trait != null) {
                try {
                    ReflectiveAccess.call(trait, "setColor", new Class<?>[]{ChatColor.class},
                            ChatColor.valueOf(spec.glowColor()));
                } catch (IllegalArgumentException ignored) { }
            }
            Class<?> gravity = Class.forName("net.citizensnpcs.trait.Gravity", false, loader);
            ReflectiveAccess.call(npc, "getOrAddTrait", gravity).ifPresent(g -> {
                        try {
                            ReflectiveAccess.call(g, "toggle");
                        } catch (Exception ignored) { }
                    });
        } catch (Exception | LinkageError ignored) { }
    }

    private Object glowingMetadataKey() {
        try {
            Class<?> metadata = Class.forName("net.citizensnpcs.api.npc.NPC$Metadata", false, getClass().getClassLoader());
            return metadata.getField("GLOWING").get(null);
        } catch (Exception | LinkageError e) {
            return null;
        }
    }

    private void applyScale(LivingEntity living, float scale) {
        try {
            org.bukkit.attribute.Attribute key = org.bukkit.attribute.Attribute.valueOf("SCALE");
            var instance = living.getAttribute(key);
            if (instance != null) instance.setBaseValue(scale);
        } catch (IllegalArgumentException | LinkageError ignored) { }
    }

    private void applyProfession(Object npc, String profession) {
        try {
            ClassLoader loader = getClass().getClassLoader();
            Class<?> traitType = Class.forName("net.citizensnpcs.trait.VillagerProfession", false, loader);
            Object trait = ReflectiveAccess.call(npc, "getOrAddTrait", traitType).orElse(null);
            if (trait == null) return;
            Villager.Profession professionValue;
            try {
                professionValue = Villager.Profession.valueOf(profession);
            } catch (IllegalArgumentException e) {
                return;
            }
            ReflectiveAccess.call(trait, "setProfession",
                    new Class<?>[]{Villager.Profession.class}, professionValue);
        } catch (Exception | LinkageError ignored) { }
    }

    private static Location align(Location loc) {
        Location copy = loc.clone();
        copy.setPitch(0.0f);
        float yaw = ((copy.getYaw() % 360) + 360) % 360;
        copy.setYaw(Math.round(yaw / 45.0f) * 45.0f);
        return copy;
    }
}
