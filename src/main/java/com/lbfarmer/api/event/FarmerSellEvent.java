package com.lbfarmer.api.event;

import com.lbfarmer.farmer.Farmer;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/** Fired after a farmer sells stored items. */
public class FarmerSellEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Farmer farmer;
    private final double amount;

    public FarmerSellEvent(Farmer farmer, double amount) { this.farmer = farmer; this.amount = amount; }
    /** @return the selling farmer. */
    public Farmer getFarmer() { return farmer; }
    /** @return the sale proceeds. */
    public double getAmount() { return amount; }
    @Override public @NotNull HandlerList getHandlers() { return HANDLERS; }
    public static @NotNull HandlerList getHandlerList() { return HANDLERS; }
}
