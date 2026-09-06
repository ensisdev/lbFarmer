package com.lbfarmer.farmer;

import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Rank-based permission entry ported from uxmFarmer's rank system.
 * Each named rank grants a set of FarmerPermission keys to its members.
 */
public final class FarmerRank {
    public enum FarmerPermission {
        COLLECT, SELL, UPGRADE, INVITE, KICK, SETTINGS, APPEARANCE, TRANSFER_LOGS
    }

    private final String name;
    private final Set<FarmerPermission> permissions = ConcurrentHashMap.newKeySet();

    public FarmerRank(String name) { this.name = Objects.requireNonNull(name); }
    public String name() { return name; }
    public Set<FarmerPermission> permissions() { return Set.copyOf(permissions); }
    public boolean has(FarmerPermission perm) { return permissions.contains(perm); }
    public void grant(FarmerPermission perm) { permissions.add(perm); }
    public void revoke(FarmerPermission perm) { permissions.remove(perm); }
    public Map<String, Boolean> snapshot() {
        Map<String, Boolean> out = new java.util.HashMap<>();
        for (FarmerPermission p : FarmerPermission.values()) out.put(p.name(), permissions.contains(p));
        return Map.copyOf(out);
    }
}
