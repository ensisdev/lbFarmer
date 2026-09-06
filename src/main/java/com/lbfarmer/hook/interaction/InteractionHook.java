package com.lbfarmer.hook.interaction;

import org.bukkit.Location;
import org.bukkit.entity.Entity;

import java.util.Optional;
import java.util.UUID;

/**
 * Visual farmer entity contract (uxmFarmer InteractionHook parity, lb style).
 * Providers spawn a clickable NPC at the farmer's position; clicks open the
 * farmer menu. All provider calls are fail-closed.
 */
public interface InteractionHook {
    String providerName();
    boolean isAvailable();
    void create(UUID farmerId, NpcSpec spec, Location location);
    void delete(UUID farmerId);
    boolean exists(UUID farmerId);

    /** Resolves a clicked real entity to its farmer id, if it is one of ours. */
    default Optional<UUID> farmerIdOf(Entity entity) {
        return Optional.empty();
    }
}
