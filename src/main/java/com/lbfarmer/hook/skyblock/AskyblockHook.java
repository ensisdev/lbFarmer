package com.lbfarmer.hook.skyblock;

import com.lbfarmer.hook.ReflectiveAccess;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import java.util.Optional;

/** Optional ASkyBlock/Iridium-compatible adapter. */
public final class AskyblockHook extends ReflectiveSkyblockHook {
    private final String pluginName;
    private final String apiClass;
    public AskyblockHook() {
        if (Bukkit.getPluginManager().getPlugin("IridiumSkyblock") != null) { pluginName="IridiumSkyblock"; apiClass="com.iridium.iridiumskyblock.IridiumSkyblock"; }
        else { pluginName="ASkyBlock"; apiClass="com.wasteofplastic.askyblock.ASkyBlockAPI"; }
    }
    @Override public String providerName() { return pluginName; }
    @Override protected String pluginName() { return pluginName; }
    @Override protected String apiClass() { return apiClass; }
    @Override protected Optional<Object> findIsland(Location location) {
        Object api = ReflectiveAccess.type(apiClass).flatMap(c -> ReflectiveAccess.callAny(c, new String[]{"getInstance", "getAPI"})).orElse(null);
        if (api == null) api = Bukkit.getPluginManager().getPlugin(pluginName);
        return ReflectiveAccess.callAny(api, new String[]{"getIslandAt", "getIslandByLocation", "getIsland"}, location)
                .flatMap(v -> v instanceof Optional<?> o ? (Optional<Object>)(Optional<?>)o : Optional.of(v));
    }
}
