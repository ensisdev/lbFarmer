package com.lbfarmer.api.event;

import com.lbfarmer.farmer.Farmer;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/** Fired when a farmer can no longer accept storage items. */
public class FarmerStorageFullEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Farmer farmer;

    public FarmerStorageFullEvent(Farmer farmer) { this.farmer = farmer; }
    /** @return the farmer whose storage is full. */
    public Farmer getFarmer() { return farmer; }
    @Override public @NotNull HandlerList getHandlers() { return HANDLERS; }
    public static @NotNull HandlerList getHandlerList() { return HANDLERS; }
}
