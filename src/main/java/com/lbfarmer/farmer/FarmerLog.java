package com.lbfarmer.farmer;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Immutable farmer activity log entry, ported from uxmFarmer's FarmerLog. */
public record FarmerLog(UUID id, UUID actor, LogType type, String detail, Instant createdAt) {
    public enum LogType { CREATE, SALE, XP_SALE, UPGRADE, PRODUCT_UPGRADE, MEMBER_ADD, MEMBER_REMOVE, ROLE_CHANGE, RELOCATE, RENAME, RETURN, SETTINGS }

    public FarmerLog {
        Objects.requireNonNull(id);
        Objects.requireNonNull(type);
        Objects.requireNonNull(createdAt);
    }

    public static FarmerLog now(UUID actor, LogType type, String detail) {
        return new FarmerLog(UUID.randomUUID(), actor, type, detail == null ? "" : detail, Instant.now());
    }
}
