package com.lbfarmer.farmer;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** Leaderboard and server-wide aggregates over the farmer population. */
public final class FarmerStats {
    private final FarmerManager farmers;
    public FarmerStats(FarmerManager farmers){this.farmers=Objects.requireNonNull(farmers);}

    /** Top farmers by lifetime earnings, richest first. */
    public List<Farmer> topByEarned(int limit){
        return farmers.snapshot().stream()
                .sorted(Comparator.comparingDouble(Farmer::getTotalEarned).reversed()
                        .thenComparing(Farmer::getItemsSold,Comparator.reverseOrder()))
                .limit(Math.max(0,limit))
                .toList();
    }

    public int farmerCount(){return farmers.snapshot().size();}

    public long totalStoredItems(){
        long total=0;
        for(Farmer farmer:farmers.snapshot())total+=farmer.totalAmount();
        return total;
    }

    public long totalItemsSold(){
        long total=0;
        for(Farmer farmer:farmers.snapshot())total+=farmer.getItemsSold();
        return total;
    }

    public double totalEarned(){
        double total=0;
        for(Farmer farmer:farmers.snapshot())total+=farmer.getTotalEarned();
        return total;
    }
}
