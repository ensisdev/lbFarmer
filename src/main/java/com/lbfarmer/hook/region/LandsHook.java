package com.lbfarmer.hook.region;

import com.lbfarmer.hook.ReflectiveAccess;
import org.bukkit.Bukkit;
import org.bukkit.Location;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Fail-closed Lands adapter isolated behind reflection. */
public final class LandsHook extends AbstractCachedRegionHook {
    private static final String API = "me.lands.LandsAPI";
    @Override public String providerName() { return "Lands"; }
    @Override public boolean isAvailable() { return Bukkit.getPluginManager().isPluginEnabled("Lands") && ReflectiveAccess.type(API).isPresent(); }
    @Override protected Optional<RegionData> lookup(Location location) {
        if (location == null || !isAvailable()) return Optional.empty();
        Object land = ReflectiveAccess.call(ReflectiveAccess.type(API).orElse(null), "getLand", location).orElse(null);
        if (land == null) return Optional.empty();
        String id = ReflectiveAccess.call(land, "getName").map(String::valueOf).orElse("");
        if (id.isBlank()) return Optional.empty();
        Set<UUID> owners = collect(ReflectiveAccess.call(land, "getOwners").orElse(null));
        Set<UUID> members = collect(ReflectiveAccess.call(land, "getMembers").orElse(null));
        members.addAll(collect(ReflectiveAccess.call(land, "getTrusted").orElse(null)));
        return Optional.of(new RegionData(id, Set.copyOf(owners), Set.copyOf(members)));
    }
    private Set<UUID> collect(Object value) {
        Set<UUID> result = new HashSet<>();
        if (value instanceof Iterable<?> iterable) for (Object item : iterable) if (item instanceof UUID uuid) result.add(uuid);
        return result;
    }
    @Override public boolean isOwner(UUID playerId, Location location) { return playerId != null && callBool("isOwner", playerId, location); }
    @Override public boolean isMember(UUID playerId, Location location) { return playerId != null && callBool("isMember", playerId, location); }
    @Override public boolean canBuild(UUID playerId, Location location) { return playerId != null && callBool("isTrusted", playerId, location); }
    private boolean callBool(String method, UUID playerId, Location location) {
        return ReflectiveAccess.call(ReflectiveAccess.type(API).orElse(null), method, playerId, location)
                .filter(Boolean.class::isInstance).map(Boolean.class::cast).orElse(false);
    }
}