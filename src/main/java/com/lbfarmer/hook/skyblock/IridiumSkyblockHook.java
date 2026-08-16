package com.lbfarmer.hook.skyblock;

import com.lbfarmer.hook.ReflectiveAccess;
import org.bukkit.Location;

import java.util.Optional;
import java.util.UUID;

/** Optional IridiumSkyblock adapter. */
public final class IridiumSkyblockHook extends ReflectiveSkyblockHook {
    private static final String API = "com.iridium.iridiumskyblock.IridiumSkyblockAPI";
    @Override public String providerName() { return "IridiumSkyblock"; }
    @Override protected String pluginName() { return "IridiumSkyblock"; }
    @Override protected String apiClass() { return API; }
    @Override protected Optional<Object> findIsland(Location location) {
        Object api = ReflectiveAccess.type(API).flatMap(c -> ReflectiveAccess.call(c, "getInstance")).orElse(null);
        if (api == null) api = ReflectiveAccess.type(API).orElse(null);
        return ReflectiveAccess.callAny(api, new String[]{"getIslandAtLocation", "getIslandByLocation", "getIslandAt"}, location)
                .flatMap(v -> v instanceof Optional<?> o ? (Optional<Object>)(Optional<?>)o : Optional.of(v));
    }
    @Override public Optional<String> islandId(Location location) {
        if (location == null || !isAvailable()) return Optional.empty();
        return findIsland(location).flatMap(i -> ReflectiveAccess.callAny(i, new String[]{"getUuid", "getUniqueId", "getUniqueID", "getIslandId", "getName"}))
                .map(v -> v instanceof Optional<?> o ? String.valueOf(o.orElse(null)) : String.valueOf(v));
    }
    @Override public boolean isMember(UUID playerId, Location location) {
        if (playerId == null) return false;
        Object island = findIsland(location).orElse(null);
        if (island == null) return false;
        Object members = ReflectiveAccess.callAny(island, new String[]{"getMembers", "getIslandMembers", "getMemberSet"}).orElse(null);
        if (members instanceof Iterable<?> values) {
            for (Object member : values) {
                Object id = ReflectiveAccess.callAny(member, new String[]{"getUserID", "getUserUuid", "getUniqueId", "getUuid"}).orElse(null);
                if (playerId.equals(id)) return true;
            }
        }
        return false;
    }
}