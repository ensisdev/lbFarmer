package com.lbfarmer.hook.region;

import com.lbfarmer.hook.ReflectiveAccess;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Reflective GriefDefender claim bridge. */
public final class GriefDefenderHook extends AbstractCachedRegionHook {
    @Override public String providerName() { return "GriefDefender"; }
    @Override public boolean isAvailable() {
        return Bukkit.getPluginManager().isPluginEnabled("GriefDefender")
                && ReflectiveAccess.hasClass("com.griefdefender.api.GriefDefender");
    }
    @Override protected Optional<RegionData> lookup(Location location) {
        if (location == null || !isAvailable()) return Optional.empty();
        try {
            Object api = ReflectiveAccess.callStatic("com.griefdefender.api.GriefDefender", "getApi", new Class<?>[0]);
            Object claim = ReflectiveAccess.call(api, "getClaimAt", new Class<?>[]{Location.class}, location);
            if (claim == null) return Optional.empty();
            Object id = ReflectiveAccess.call(claim, "getUniqueId", new Class<?>[0]);
            if (id == null) return Optional.empty();
            return Optional.of(new RegionData(String.valueOf(id), Set.of(), Set.of()));
        } catch (Exception e) { return Optional.empty(); }
    }
    @Override public boolean isOwner(UUID playerId, Location location) {
        return data(location).isPresent() && canBuild(playerId, location);
    }
    @Override public boolean isMember(UUID playerId, Location location) {
        return data(location).isPresent() && canBuild(playerId, location);
    }
    @Override public boolean canBuild(UUID playerId, Location location) {
        if (playerId == null || location == null || !isAvailable()) return false;
        Player player = Bukkit.getPlayer(playerId);
        if (player == null) return false;
        try {
            Object api = ReflectiveAccess.callStatic("com.griefdefender.api.GriefDefender", "getApi", new Class<?>[0]);
            Object ok = ReflectiveAccess.call(api, "canBreak", new Class<?>[]{Player.class, Location.class}, player, location);
            return !(ok instanceof Boolean b) || b;
        } catch (Exception e) { return false; }
    }
}
