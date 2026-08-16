package com.lbfarmer.hook.skyblock;

import com.lbfarmer.hook.ReflectiveAccess;
import org.bukkit.Location;
import java.util.Optional;

/** Optional SuperiorSkyblock2 adapter. */
public final class SuperiorSkyblockHook extends ReflectiveSkyblockHook {
    private static final String API = "com.bgsoftware.superiorskyblock.api.SuperiorSkyblockAPI";
    @Override public String providerName() { return "SuperiorSkyblock2"; }
    @Override protected String pluginName() { return "SuperiorSkyblock2"; }
    @Override protected String apiClass() { return API; }
    @Override protected Optional<Object> findIsland(Location location) { return ReflectiveAccess.type(API).flatMap(c -> ReflectiveAccess.call(c, "getIslandAt", location)); }
}
