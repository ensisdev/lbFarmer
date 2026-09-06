package com.lbfarmer.hook.permission;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.UUID;

/** Default backend: delegates to Bukkit's permission check for online players. */
public final class DefaultPermissionHook implements PermissionHook {
    @Override public String providerName() { return "default"; }
    @Override public boolean isAvailable() { return true; }
    @Override public boolean has(UUID player, String permission) {
        Player online = player == null ? null : Bukkit.getPlayer(player);
        return online != null && online.hasPermission(permission);
    }
    @Override public void invalidate(UUID player) { }
}
