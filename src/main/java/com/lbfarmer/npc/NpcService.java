package com.lbfarmer.npc;

import com.lbfarmer.config.AppearanceConfig;
import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.farmer.FarmerManager;
import com.lbfarmer.hook.interaction.InteractionHook;
import com.lbfarmer.hook.interaction.NoneInteractionHook;
import com.lbfarmer.hook.interaction.NpcSpec;
import com.lbfarmer.scheduler.SchedulerAdapter;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Owns farmer world visuals (NPCs). Mirrors MarkerService's lifecycle:
 * create on purchase, update on appearance/level change, remove on delete,
 * full rebuild on enable. All provider calls run on the farmer's region thread.
 */
public final class NpcService implements AutoCloseable {
    private final SchedulerAdapter scheduler;
    private final FarmerManager farmers;
    private volatile AppearanceConfig appearance;
    private final ConcurrentMap<UUID, Boolean> created = new ConcurrentHashMap<>();
    private volatile InteractionHook hook = new NoneInteractionHook();

    public NpcService(SchedulerAdapter scheduler, FarmerManager farmers, AppearanceConfig appearance) {
        this.scheduler = Objects.requireNonNull(scheduler);
        this.farmers = Objects.requireNonNull(farmers);
        this.appearance = Objects.requireNonNull(appearance);
    }

    public void setHook(InteractionHook hook) {
        this.hook = hook == null ? new NoneInteractionHook() : hook;
    }

    public void setAppearance(AppearanceConfig appearance) {
        if (appearance != null) this.appearance = appearance;
    }

    public boolean available() {
        InteractionHook h = hook;
        return h != null && !(h instanceof NoneInteractionHook) && h.isAvailable();
    }

    public void create(Farmer farmer) {
        if (!available() || farmer == null) return;
        Location location = locationOf(farmer);
        if (location == null) return;
        NpcSpec spec = specOf(farmer);
        UUID id = farmer.getId();
        scheduler.runAt(location, () -> {
            try {
                hook.create(id, spec, location);
                created.put(id, true);
            } catch (Exception | LinkageError e) {
                Bukkit.getLogger().warning("lbFarmer NPC create failed: " + e);
            }
        });
    }

    public void update(Farmer farmer) {
        if (!available() || farmer == null) return;
        Location location = locationOf(farmer);
        if (location == null) return;
        NpcSpec spec = specOf(farmer);
        UUID id = farmer.getId();
        scheduler.runAt(location, () -> {
            try {
                hook.delete(id);
                hook.create(id, spec, location);
                created.put(id, true);
            } catch (Exception | LinkageError e) {
                Bukkit.getLogger().warning("lbFarmer NPC update failed: " + e);
            }
        });
    }

    public void remove(Farmer farmer) {
        if (farmer == null) return;
        created.remove(farmer.getId());
        if (!available()) return;
        Location location = locationOf(farmer);
        if (location == null) {
            try {
                hook.delete(farmer.getId());
            } catch (Exception | LinkageError ignored) { }
            return;
        }
        UUID id = farmer.getId();
        scheduler.runAt(location, () -> {
            try {
                hook.delete(id);
            } catch (Exception | LinkageError ignored) { }
        });
    }

    public void refreshAll(Iterable<Farmer> all) {
        if (!available() || all == null) return;
        for (Farmer farmer : all) create(farmer);
    }

    /** Resolves a clicked entity to its farmer via the active provider. */
    public Optional<Farmer> farmerOf(Entity entity) {
        InteractionHook h = hook;
        if (h == null || entity == null) return Optional.empty();
        try {
            return h.farmerIdOf(entity).map(farmers::getFarmer);
        } catch (Exception | LinkageError e) {
            return Optional.empty();
        }
    }

    NpcSpec specOf(Farmer farmer) {
        String entityType = farmer.getEntityType();
        if (entityType == null || entityType.isBlank()) entityType = appearance.defaultType();
        String profession = farmer.getProfession();
        if (profession == null || profession.isBlank()) profession = appearance.defaultProfession();
        return new NpcSpec(appearance.name(), entityType, farmer.isBaby(), profession,
                farmer.isGlowing() || appearance.defaultGlowing(),
                farmer.getGlowColor(), "", "", "",
                (float) appearance.scaleFor(entityType), appearance.useName());
    }

    private Location locationOf(Farmer farmer) {
        World world = Bukkit.getWorld(farmer.getWorldId());
        return world == null ? null : new Location(world, farmer.getX(), farmer.getY(), farmer.getZ());
    }

    @Override public void close() {
        InteractionHook h = hook;
        if (h != null && !(h instanceof NoneInteractionHook)) {
            for (UUID id : created.keySet()) {
                try {
                    h.delete(id);
                } catch (Exception | LinkageError ignored) { }
            }
        }
        created.clear();
    }
}
