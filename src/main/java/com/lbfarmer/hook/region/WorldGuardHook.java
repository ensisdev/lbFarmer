package com.lbfarmer.hook.region;

import com.lbfarmer.hook.ReflectiveAccess;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import java.util.*;

/** Fail-closed WorldGuard adapter isolated behind reflection. */
public final class WorldGuardHook extends AbstractCachedRegionHook {
    private static final String WG = "com.sk89q.worldguard.WorldGuard";
    @Override public String providerName() { return "WorldGuard"; }
    @Override public boolean isAvailable() { return Bukkit.getPluginManager().isPluginEnabled("WorldGuard") && ReflectiveAccess.type(WG).isPresent(); }
    @Override protected Optional<RegionData> lookup(Location location) {
        if (!isAvailable()) return Optional.empty();
        Object instance = ReflectiveAccess.type(WG).flatMap(c -> ReflectiveAccess.call(c, "getInstance")).orElse(null);
        Object platform = ReflectiveAccess.call(instance, "getPlatform").orElse(null);
        Object container = ReflectiveAccess.call(platform, "getRegionContainer").orElse(null);
        Object query = ReflectiveAccess.call(container, "createQuery").orElse(null);
        Object adapted = ReflectiveAccess.type("com.sk89q.worldedit.bukkit.BukkitAdapter").flatMap(c -> ReflectiveAccess.call(c, "adapt", location)).orElse(null);
        Object set = ReflectiveAccess.call(query, "getApplicableRegions", adapted).orElse(null);
        if (!(set instanceof Iterable<?> regions)) return Optional.empty();
        Set<UUID> owners = new HashSet<>(), members = new HashSet<>(); StringBuilder id = new StringBuilder();
        for (Object region : regions) {
            String current = ReflectiveAccess.call(region, "getId").map(String::valueOf).orElse("");
            if (current.equalsIgnoreCase("__global__")) continue;
            if (!id.isEmpty()) id.append(','); id.append(current);
            collect(ReflectiveAccess.call(region, "getOwners").orElse(null), owners);
            collect(ReflectiveAccess.call(region, "getMembers").orElse(null), members);
        }
        return id.isEmpty() ? Optional.empty() : Optional.of(new RegionData(id.toString(), Set.copyOf(owners), Set.copyOf(members)));
    }
    private void collect(Object domain, Set<UUID> into) {
        Object ids = ReflectiveAccess.call(domain, "getUniqueIds").orElse(null);
        if (ids instanceof Iterable<?> values) for (Object value : values) if (value instanceof UUID uuid) into.add(uuid);
    }
    @Override public boolean isOwner(UUID playerId, Location location) { return playerId != null && data(location).map(d -> d.owners().contains(playerId)).orElse(false); }
    @Override public boolean isMember(UUID playerId, Location location) { return playerId != null && data(location).map(d -> d.members().contains(playerId)).orElse(false); }
    @Override public boolean canBuild(UUID playerId, Location location) {
        if (playerId == null || location == null || !isAvailable()) return false;
        Object player = Bukkit.getPlayer(playerId); if (player == null) return false;
        Object plugin = Bukkit.getPluginManager().getPlugin("WorldGuard");
        Object localPlayer = ReflectiveAccess.call(plugin, "wrapPlayer", player).orElse(null);
        Object instance = ReflectiveAccess.type(WG).flatMap(c -> ReflectiveAccess.call(c, "getInstance")).orElse(null);
        Object platform = ReflectiveAccess.call(instance, "getPlatform").orElse(null);
        Object container = ReflectiveAccess.call(platform, "getRegionContainer").orElse(null);
        Object query = ReflectiveAccess.call(container, "createQuery").orElse(null);
        Object adapted = ReflectiveAccess.type("com.sk89q.worldedit.bukkit.BukkitAdapter").flatMap(c -> ReflectiveAccess.call(c, "adapt", location)).orElse(null);
        return ReflectiveAccess.call(query, "testBuild", adapted, localPlayer).filter(Boolean.class::isInstance).map(Boolean.class::cast).orElse(false);
    }
}
