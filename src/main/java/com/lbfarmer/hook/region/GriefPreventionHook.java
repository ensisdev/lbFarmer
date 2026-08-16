package com.lbfarmer.hook.region;

import com.lbfarmer.hook.ReflectiveAccess;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import java.util.*;

/** Fail-closed GriefPrevention claim adapter isolated behind reflection. */
public final class GriefPreventionHook extends AbstractCachedRegionHook {
    private static final String API = "me.ryanhamshire.GriefPrevention.GriefPrevention";
    @Override public String providerName() { return "GriefPrevention"; }
    @Override public boolean isAvailable() { return Bukkit.getPluginManager().isPluginEnabled("GriefPrevention") && ReflectiveAccess.type(API).isPresent(); }
    private Optional<Object> claim(Location location) {
        Object plugin = Bukkit.getPluginManager().getPlugin("GriefPrevention");
        Object store = ReflectiveAccess.call(plugin, "getDataStore").orElse(null);
        if (store == null) store = field(plugin, "dataStore");
        return ReflectiveAccess.call(store, "getClaimAt", location, true, null);
    }
    @Override protected Optional<RegionData> lookup(Location location) {
        Object claim = claim(location).orElse(null); if (claim == null) return Optional.empty();
        UUID owner = ReflectiveAccess.call(claim, "getOwnerID").filter(UUID.class::isInstance).map(UUID.class::cast).orElse(null);
        String id = ReflectiveAccess.call(claim, "getID").map(String::valueOf).orElse("");
        return id.isBlank() ? Optional.empty() : Optional.of(new RegionData(id, owner == null ? Set.of() : Set.of(owner), Set.of()));
    }
    private Object field(Object target, String name) { try { var f=target.getClass().getField(name); return f.get(target); } catch (ReflectiveOperationException | RuntimeException e) { return null; } }
    @Override public boolean isOwner(UUID playerId, Location location) { return playerId != null && data(location).map(d -> d.owners().contains(playerId)).orElse(false); }
    @Override public boolean isMember(UUID playerId, Location location) {
        if (playerId == null) return false;
        Object c = claim(location).orElse(null);
        return ReflectiveAccess.callAny(c, new String[]{"hasExplicitPermission", "hasPermission"}, playerId).filter(Boolean.class::isInstance).map(Boolean.class::cast).orElse(false);
    }
    @Override public boolean canBuild(UUID playerId, Location location) {
        if (playerId == null) return false; Object player = Bukkit.getPlayer(playerId); if (player == null) return false;
        Object result = ReflectiveAccess.call(claim(location).orElse(null), "allowBuild", player, org.bukkit.Material.STONE).orElse("denied");
        return result == null;
    }
}
