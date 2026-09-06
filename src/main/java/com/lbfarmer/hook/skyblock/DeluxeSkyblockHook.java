package com.lbfarmer.hook.skyblock;

import com.lbfarmer.hook.ReflectiveAccess;
import org.bukkit.Location;

import java.util.Optional;

/** Optional DeluxeSkyblock adapter (API shapes mirrored from uxmFarmer). */
public final class DeluxeSkyblockHook extends ReflectiveSkyblockHook {
    private static final String CACHE = "me.sedattr.skyblockapi.cache.IslandCache";

    @Override public String providerName() { return "DeluxeSkyblock"; }
    @Override protected String pluginName() { return "DeluxeSkyblock"; }
    @Override protected String apiClass() { return CACHE; }

    @Override protected Optional<Object> findIsland(Location location) {
        if (location == null || !isAvailable()) return Optional.empty();
        return ReflectiveAccess.type(CACHE)
                .flatMap(c -> ReflectiveAccess.call(c, "getIslandInLocation", location));
    }
}
