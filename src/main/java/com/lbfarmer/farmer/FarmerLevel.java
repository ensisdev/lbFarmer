package com.lbfarmer.farmer;

import java.util.Objects;

/** Immutable farmer level definition. */
public record FarmerLevel(int level, long capacity, double upgradePrice,
                          String permission, double taxRate) {
    public FarmerLevel {
        if (level < 1) throw new IllegalArgumentException("level must be positive");
        if (capacity < 0) throw new IllegalArgumentException("capacity must not be negative");
        if (!Double.isFinite(upgradePrice) || upgradePrice < 0) throw new IllegalArgumentException("invalid upgrade price");
        if (!Double.isFinite(taxRate) || taxRate < 0 || taxRate > 1) throw new IllegalArgumentException("tax rate must be between 0 and 1");
        permission = Objects.requireNonNullElse(permission, "");
    }

    /** Compatibility accessor. */
    public double getUpgradeCost() { return upgradePrice; }
    public int getLevel() { return level; }
    public long getCapacity() { return capacity; }
}
