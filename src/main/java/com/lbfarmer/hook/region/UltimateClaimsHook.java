package com.lbfarmer.hook.region;

import com.lbfarmer.hook.ReflectiveAccess;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Reflective UltimateClaims bridge (API shapes mirrored from uxmFarmer). */
public final class UltimateClaimsHook extends AbstractCachedRegionHook {
    @Override public String providerName() { return "UltimateClaims"; }

    @Override public boolean isAvailable() {
        return Bukkit.getPluginManager().isPluginEnabled("UltimateClaims")
                && ReflectiveAccess.hasClass("com.songoda.ultimateclaims.UltimateClaims");
    }

    @Override protected Optional<RegionData> lookup(Location location) {
        Object claim = claimAt(location);
        if (claim == null) return Optional.empty();
        Object id = ReflectiveAccess.call(claim, "getId").orElse(null);
        if (id == null) return Optional.empty();
        return Optional.of(new RegionData(String.valueOf(id), Set.of(), Set.of()));
    }

    @Override public boolean isOwner(UUID playerId, Location location) {
        Object claim = claimAt(location);
        if (claim == null || playerId == null) return false;
        Object owner = ReflectiveAccess.call(claim, "getOwner").orElse(null);
        if (owner == null) return false;
        if (owner instanceof UUID uuid) return uuid.equals(playerId);
        Object uuid = ReflectiveAccess.callAny(owner, new String[]{"getUniqueId", "getUniqueID", "getUuid"})
                .orElse(null);
        return playerId.equals(uuid);
    }

    @Override public boolean isMember(UUID playerId, Location location) {
        return canBuild(playerId, location);
    }

    @Override public boolean canBuild(UUID playerId, Location location) {
        Object claim = claimAt(location);
        if (claim == null || playerId == null) return false;
        OfflinePlayer offline = Bukkit.getOfflinePlayer(playerId);
        return ReflectiveAccess.call(claim, "isOwnerOrMember", offline)
                .filter(Boolean.class::isInstance).map(Boolean.class::cast).orElse(false);
    }

    private Object claimAt(Location location) {
        if (location == null || location.getWorld() == null || location.getChunk() == null
                || !isAvailable()) return null;
        try {
            Object plugin = Bukkit.getPluginManager().getPlugin("UltimateClaims");
            if (plugin == null) return null;
            Object manager = ReflectiveAccess.call(plugin, "getClaimManager").orElse(null);
            if (manager == null) return null;
            return ReflectiveAccess.call(manager, "getClaim", location.getChunk()).orElse(null);
        } catch (Exception | LinkageError e) {
            return null;
        }
    }
}
