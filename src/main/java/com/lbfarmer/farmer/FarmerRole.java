package com.lbfarmer.farmer;

/** Farmer access roles ordered from least to most privileged. */
public enum FarmerRole {
    COOP(0), MEMBER(1), OWNER(2);

    private final int weight;
    FarmerRole(int weight) { this.weight = weight; }

    /** Returns whether this role includes the requested role's permissions. */
    public boolean includes(FarmerRole required) {
        return required != null && weight >= required.weight;
    }
}
