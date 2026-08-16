package com.lbfarmer.api.event;

import com.lbfarmer.farmer.Farmer;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/** Fired after a farmer is created. */
public class FarmerCreateEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Farmer farmer;

    public FarmerCreateEvent(Farmer farmer) { this.farmer = farmer; }
    /** @return the created farmer. */
    public Farmer getFarmer() { return farmer; }
    @Override public @NotNull HandlerList getHandlers() { return HANDLERS; }
    public static @NotNull HandlerList getHandlerList() { return HANDLERS; }
}
