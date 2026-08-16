package com.lbfarmer.hook.hologram;

import com.lbfarmer.hook.ReflectiveAccess;
import org.bukkit.Location;
import java.util.List;

/** Optional DecentHolograms adapter through its static DHAPI facade. */
public final class DecentHologramsHook implements HologramHook {
    private static final String API = "eu.decentsoftware.holograms.api.DHAPI";
    @Override public String providerName() { return "DecentHolograms"; }
    @Override public boolean isAvailable() { return ReflectiveAccess.type(API).isPresent(); }
    @Override public boolean create(String id, Location location, List<String> lines) {
        if (!valid(id, location, lines) || !isAvailable()) return false;
        delete(id);
        return ReflectiveAccess.type(API).flatMap(c -> ReflectiveAccess.call(c, "createHologram", id, location, true, List.copyOf(lines))).isPresent();
    }
    @Override public boolean update(String id, List<String> lines) {
        if (id == null || id.isBlank() || lines == null || !isAvailable()) return false;
        Object hologram = ReflectiveAccess.type(API).flatMap(c -> ReflectiveAccess.call(c, "getHologram", id)).orElse(null);
        return hologram != null && ReflectiveAccess.type(API).flatMap(c -> ReflectiveAccess.call(c, "setHologramLines", hologram, List.copyOf(lines))).isPresent();
    }
    @Override public boolean delete(String id) {
        if (id == null || id.isBlank() || !isAvailable()) return false;
        Object hologram = ReflectiveAccess.type(API).flatMap(c -> ReflectiveAccess.call(c, "getHologram", id)).orElse(null);
        return hologram != null && ReflectiveAccess.type(API).flatMap(c -> ReflectiveAccess.call(c, "removeHologram", id)).isPresent();
    }
    private boolean valid(String id, Location location, List<String> lines) { return id != null && !id.isBlank() && location != null && location.getWorld() != null && lines != null; }
}
