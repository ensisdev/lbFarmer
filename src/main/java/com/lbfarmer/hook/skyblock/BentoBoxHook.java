package com.lbfarmer.hook.skyblock;

import com.lbfarmer.hook.ReflectiveAccess;
import org.bukkit.Location;
import java.util.Optional;

/** Optional BentoBox adapter. */
public final class BentoBoxHook extends ReflectiveSkyblockHook {
    private static final String API = "world.bentobox.bentobox.BentoBox";
    @Override public String providerName() { return "BentoBox"; }
    @Override protected String pluginName() { return "BentoBox"; }
    @Override protected String apiClass() { return API; }
    @Override protected Optional<Object> findIsland(Location location) {
        Object instance = ReflectiveAccess.type(API).flatMap(c -> ReflectiveAccess.call(c, "getInstance")).orElse(null);
        Object manager = ReflectiveAccess.call(instance, "getIslands").orElse(null);
        return ReflectiveAccess.call(manager, "getIslandAt", location).flatMap(v -> v instanceof Optional<?> o ? (Optional<Object>)(Optional<?>)o : Optional.of(v));
    }
}
