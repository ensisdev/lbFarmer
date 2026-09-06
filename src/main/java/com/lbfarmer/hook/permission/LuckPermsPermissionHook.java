package com.lbfarmer.hook.permission;

import com.lbfarmer.hook.ReflectiveAccess;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Reflective LuckPerms backend with a small TTL cache (mirrors uxmFarmer's
 * Paper/Folia LuckPerms handlers + clearpermcache command).
 */
public final class LuckPermsPermissionHook implements PermissionHook {
    private static final long TTL_MS = 10_000L;
    private final Map<String, Entry> cache = new ConcurrentHashMap<>();

    private record Entry(boolean value, long at) { }

    @Override public String providerName() { return "LuckPerms"; }
    @Override public boolean isAvailable() {
        return Bukkit.getPluginManager().getPlugin("LuckPerms") != null
                && ReflectiveAccess.hasClass("net.luckperms.api.LuckPermsProvider");
    }
    @Override public boolean has(UUID player, String permission) {
        if (!isAvailable()) return fallback(player, permission);
        String key = player + ":" + permission;
        Entry e = cache.get(key);
        if (e != null && System.currentTimeMillis() - e.at() < TTL_MS) return e.value();
        boolean result = fallback(player, permission);
        try {
            Object api = ReflectiveAccess.callStatic("net.luckperms.api.LuckPermsProvider", "getApi", new Class<?>[0]);
            Object userManager = ReflectiveAccess.call(api, "getUserManager", new Class<?>[0]);
            Object user = ReflectiveAccess.call(userManager, "getUser", new Class<?>[]{UUID.class}, player);
            if (user != null) {
                Object data = ReflectiveAccess.call(user, "getCachedData", new Class<?>[0]);
                Object perms = ReflectiveAccess.call(data, "getPermissionData", new Class<?>[0]);
                Object check = ReflectiveAccess.call(perms, "checkPermission", new Class<?>[]{String.class}, permission);
                Object asBool = ReflectiveAccess.call(check, "asBoolean", new Class<?>[0]);
                if (asBool instanceof Boolean b) result = b;
            }
        } catch (Exception ignored) { result = fallback(player, permission); }
        cache.put(key, new Entry(result, System.currentTimeMillis()));
        return result;
    }
    @Override public void invalidate(UUID player) {
        if (player == null) { cache.clear(); return; }
        cache.keySet().removeIf(k -> k.startsWith(player.toString()));
    }
    @Override public void invalidateAll() { cache.clear(); }

    private static boolean fallback(UUID player, String permission) {
        Player online = player == null ? null : Bukkit.getPlayer(player);
        return online != null && online.hasPermission(permission);
    }
}
