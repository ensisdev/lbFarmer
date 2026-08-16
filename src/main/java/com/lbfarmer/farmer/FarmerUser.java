package com.lbfarmer.farmer;

import java.util.Objects;
import java.util.UUID;

/** Immutable association between a player and a farmer role. */
public record FarmerUser(UUID playerId, FarmerRole role) {
    public FarmerUser {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(role, "role");
    }
    public UUID getPlayerId() { return playerId; }
    public FarmerRole getRole() { return role; }
}
