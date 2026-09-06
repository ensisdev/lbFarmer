package com.lbfarmer.hook.skyblock;

import com.lbfarmer.hook.ReflectiveAccess;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import java.util.*;

/** Shared fail-closed implementation for optional island APIs. */
abstract class ReflectiveSkyblockHook implements SkyblockHook {
    protected abstract String pluginName();
    protected abstract String apiClass();
    protected abstract Optional<Object> findIsland(Location location);
    @Override public boolean isAvailable() { return Bukkit.getPluginManager().isPluginEnabled(pluginName()) && ReflectiveAccess.type(apiClass()).isPresent(); }
    @Override public Optional<String> islandId(Location location) {
        if (location == null || !isAvailable()) return Optional.empty();
        return findIsland(location).flatMap(i -> ReflectiveAccess.callAny(i, new String[]{"getUniqueId", "getUniqueID", "getIslandId", "getIslandUUID", "getName"})).map(String::valueOf);
    }
    @Override public boolean isOwner(UUID playerId, Location location) {
        if (playerId == null) return false;
        Object island = findIsland(location).orElse(null);
        Object owner = ReflectiveAccess.callAny(island, new String[]{"getOwner", "getOwnerUUID", "getOwnerUniqueId"}).orElse(null);
        if (owner instanceof UUID uuid) return uuid.equals(playerId);
        Object uuid = ReflectiveAccess.callAny(owner, new String[]{"getUniqueId", "getUniqueID", "getUuid"}).orElse(null);
        return playerId.equals(uuid);
    }
    @Override public boolean isMember(UUID playerId, Location location) {
        if (playerId == null) return false;
        Object island = findIsland(location).orElse(null);
        for (String method : new String[]{"isMember", "isIslandMember", "hasMember"}) {
            Optional<Object> value = ReflectiveAccess.call(island, method, playerId);
            if (value.filter(Boolean.class::isInstance).map(Boolean.class::cast).orElse(false)) return true;
        }
        Object members = ReflectiveAccess.callAny(island, new String[]{"getMembers", "getIslandMembers", "getMemberSet"}).orElse(null);
        if (members instanceof Map<?,?> map) return map.containsKey(playerId);
        if (members instanceof Iterable<?> values) for (Object member : values) {
            if (playerId.equals(member)) return true;
            if (playerId.equals(ReflectiveAccess.callAny(member, new String[]{"getUniqueId", "getUniqueID", "getUuid"}).orElse(null))) return true;
        }
        return false;
    }
}
