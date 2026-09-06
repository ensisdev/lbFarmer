package com.lbfarmer.hook.skyblock;

import com.lbfarmer.hook.ReflectiveAccess;
import org.bukkit.Location;

import java.util.Optional;

/** Optional FabledSkyBlock adapter (API shapes mirrored from uxmFarmer). */
public final class FabledSkyblockHook extends ReflectiveSkyblockHook {
    private static final String API = "com.songoda.skyblock.api.SkyBlockAPI";

    @Override public String providerName() { return "FabledSkyBlock"; }
    @Override protected String pluginName() { return "FabledSkyBlock"; }
    @Override protected String apiClass() { return API; }

    @Override protected Optional<Object> findIsland(Location location) {
        if (location == null || !isAvailable()) return Optional.empty();
        Optional<Object> manager = ReflectiveAccess.type(API)
                .flatMap(c -> ReflectiveAccess.call(c, "getIslandManager"));
        if (manager.isEmpty()) return Optional.empty();
        Optional<Object> wrapper = ReflectiveAccess.call(manager.get(), "getIslandAtLocation", location);
        if (wrapper.isEmpty()) return Optional.empty();
        Optional<Object> inner = ReflectiveAccess.call(wrapper.get(), "getIsland");
        return inner.isPresent() ? inner : wrapper;
    }
}
