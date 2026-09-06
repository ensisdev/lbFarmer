package com.lbfarmer.hook.permission;

import java.util.UUID;

/** Permission backend ported from uxmFarmer's PermissionHandler (LuckPerms / default). */
public interface PermissionHook {
    String providerName();
    boolean isAvailable();
    boolean has(UUID player, String permission);
    void invalidate(UUID player);
    default void invalidateAll() { }
}
