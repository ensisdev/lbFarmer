package com.lbfarmer.hook.region;

import com.lbfarmer.hook.ReflectiveAccess;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import java.util.*;

/** Fail-closed Towny adapter isolated behind reflection. */
public final class TownyHook extends AbstractCachedRegionHook {
    private static final String API = "com.palmergames.bukkit.towny.TownyAPI";
    @Override public String providerName() { return "Towny"; }
    @Override public boolean isAvailable() { return Bukkit.getPluginManager().isPluginEnabled("Towny") && ReflectiveAccess.type(API).isPresent(); }
    private Optional<Object> townBlock(Location location) {
        if (!isAvailable()) return Optional.empty();
        return ReflectiveAccess.type(API).flatMap(c -> ReflectiveAccess.call(c, "getInstance")).flatMap(api -> ReflectiveAccess.call(api, "getTownBlock", location));
    }
    @Override protected Optional<RegionData> lookup(Location location) {
        Object block = townBlock(location).orElse(null); if (block == null) return Optional.empty();
        Object town = ReflectiveAccess.call(block, "getTownOrNull").orElseGet(() -> ReflectiveAccess.call(block, "getTown").orElse(null));
        String id = ReflectiveAccess.call(block, "getUUID").map(String::valueOf).orElseGet(() -> ReflectiveAccess.call(block, "toString").map(String::valueOf).orElse(""));
        if (town == null || id.isBlank()) return Optional.empty();
        Set<UUID> owners = new HashSet<>(), members = new HashSet<>();
        addResident(ReflectiveAccess.call(town, "getMayor").orElse(null), owners);
        Object residents = ReflectiveAccess.call(town, "getResidents").orElse(null);
        if (residents instanceof Iterable<?> iterable) for (Object resident : iterable) addResident(resident, members);
        return Optional.of(new RegionData(id, Set.copyOf(owners), Set.copyOf(members)));
    }
    private void addResident(Object resident, Set<UUID> set) { ReflectiveAccess.callAny(resident, new String[]{"getUUID", "getUuid"}).filter(UUID.class::isInstance).map(UUID.class::cast).ifPresent(set::add); }
    @Override public boolean isOwner(UUID playerId, Location location) { return playerId != null && data(location).map(d -> d.owners().contains(playerId)).orElse(false); }
    @Override public boolean isMember(UUID playerId, Location location) { return playerId != null && data(location).map(d -> d.members().contains(playerId)).orElse(false); }
    @Override public boolean canBuild(UUID playerId, Location location) { return isOwner(playerId, location) || isMember(playerId, location); }
}
