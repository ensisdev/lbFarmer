package com.lbfarmer.hook.skyblock;

import org.bukkit.Location;
import java.util.Optional;
import java.util.UUID;

/** Fail-closed island identity and authorization contract. */
public interface SkyblockHook {
    String providerName();
    boolean isAvailable();
    Optional<String> islandId(Location location);
    boolean isOwner(UUID playerId, Location location);
    boolean isMember(UUID playerId, Location location);
    default boolean canAccessIsland(UUID playerId, Location location) { return isOwner(playerId, location) || isMember(playerId, location); }
}
