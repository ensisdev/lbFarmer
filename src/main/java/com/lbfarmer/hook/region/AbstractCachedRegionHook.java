package com.lbfarmer.hook.region;

import org.bukkit.Location;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Short-lived cache for optional provider region lookups. Must be used on the server thread. */
abstract class AbstractCachedRegionHook implements RegionHook {
    private static final long TTL_NANOS = 2_000_000_000L;
    private final Map<Key, Entry> cache = new ConcurrentHashMap<>();

    protected abstract Optional<RegionData> lookup(Location location);

    protected final Optional<RegionData> data(Location location) {
        if (location == null || location.getWorld() == null) return Optional.empty();
        Key key = new Key(location.getWorld().getUID().toString(), location.getBlockX() >> 4, location.getBlockZ() >> 4);
        long now = System.nanoTime();
        Entry old = cache.get(key);
        if (old != null && now - old.created < TTL_NANOS) return old.data;
        Optional<RegionData> loaded = lookup(location);
        cache.put(key, new Entry(now, loaded));
        return loaded;
    }

    @Override public Optional<String> regionId(Location location) { return data(location).map(RegionData::id); }
    @Override public void invalidate(Location location) {
        if (location == null || location.getWorld() == null) return;
        cache.remove(new Key(location.getWorld().getUID().toString(), location.getBlockX() >> 4, location.getBlockZ() >> 4));
    }
    @Override public void close() { cache.clear(); }

    protected record RegionData(String id, java.util.Set<java.util.UUID> owners, java.util.Set<java.util.UUID> members) { }
    private record Key(String world, int chunkX, int chunkZ) { }
    private record Entry(long created, Optional<RegionData> data) { }
}
