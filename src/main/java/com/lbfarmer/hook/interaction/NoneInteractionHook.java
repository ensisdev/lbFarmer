package com.lbfarmer.hook.interaction;

import org.bukkit.Location;

import java.util.UUID;

/** Command/hologram-only interaction: no world entity is spawned. */
public final class NoneInteractionHook implements InteractionHook {
    @Override public String providerName() { return "none"; }
    @Override public boolean isAvailable() { return true; }
    @Override public void create(UUID farmerId, NpcSpec spec, Location location) { }
    @Override public void delete(UUID farmerId) { }
    @Override public boolean exists(UUID farmerId) { return false; }
}
