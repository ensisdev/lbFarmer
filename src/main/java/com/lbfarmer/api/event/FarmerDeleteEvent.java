package com.lbfarmer.api.event;

import com.lbfarmer.farmer.Farmer;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/** Fired after a farmer is deleted. */
public class FarmerDeleteEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Farmer farmer;
    private final Player remover;

    public FarmerDeleteEvent(Farmer farmer,Player remover){this.farmer=farmer;this.remover=remover;}
    /** @return the deleted farmer. */
    public Farmer getFarmer(){return farmer;}
    /** @return the player who deleted it, or null if not player-initiated. */
    public Player getRemover(){return remover;}
    @Override public @NotNull HandlerList getHandlers(){return HANDLERS;}
    public static @NotNull HandlerList getHandlerList(){return HANDLERS;}
}