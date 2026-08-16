package com.lbfarmer.hook.region;

import org.bukkit.Location;
import java.util.Optional;
import java.util.UUID;

/** Fail-closed region identity and authorization contract. */
public interface RegionHook extends AutoCloseable {
    String providerName();
    boolean isAvailable();
    Optional<String> regionId(Location location);
    boolean isOwner(UUID playerId, Location location);
    boolean isMember(UUID playerId, Location location);
    boolean canBuild(UUID playerId, Location location);
    default boolean canAccess(UUID playerId, Location location) { return isOwner(playerId, location) || isMember(playerId, location) || canBuild(playerId, location); }
    default void invalidate(Location location) { }
    @Override default void close() { }
}
