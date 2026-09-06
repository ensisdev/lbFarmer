package com.lbfarmer.hook.region;

import com.lbfarmer.hook.ReflectiveAccess;
import org.bukkit.Bukkit;
import org.bukkit.Location;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Reflective ProtectionStones region bridge. */
public final class ProtectionStonesHook extends AbstractCachedRegionHook {
    @Override public String providerName() { return "ProtectionStones"; }
    @Override public boolean isAvailable() {
        return Bukkit.getPluginManager().isPluginEnabled("ProtectionStones")
                && ReflectiveAccess.hasClass("dev.espi.protectionstones.ProtectionStones");
    }
    @Override protected Optional<RegionData> lookup(Location location) {
        if (location == null || !isAvailable()) return Optional.empty();
        try {
            Object region = ReflectiveAccess.callStatic("dev.espi.protectionstones.ProtectionStones",
                    "getRegion", new Class<?>[]{Location.class}, location);
            if (region == null) return Optional.empty();
            Object id = ReflectiveAccess.call(region, "getId", new Class<?>[0]);
            if (id == null || String.valueOf(id).isBlank()) return Optional.empty();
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
        try {
            Object region = ReflectiveAccess.callStatic("dev.espi.protectionstones.ProtectionStones",
                    "getRegion", new Class<?>[]{Location.class}, location);
            if (region == null) return true;
            org.bukkit.entity.Player player = Bukkit.getPlayer(playerId);
            if (player == null) return false;
            Object ok = ReflectiveAccess.call(region, "canBuild",
                    new Class<?>[]{org.bukkit.entity.Player.class}, player);
            return !(ok instanceof Boolean b) || b;
        } catch (Exception e) { return false; }
    }
}
