package com.lbfarmer.hook.hologram;

import org.bukkit.Location;
import java.util.List;

/** Creates, updates and deletes holograms through an optional provider. */
public interface HologramHook {
    String providerName();
    boolean isAvailable();
    boolean create(String id, Location location, List<String> lines);
    boolean update(String id, List<String> lines);
    boolean delete(String id);
}
