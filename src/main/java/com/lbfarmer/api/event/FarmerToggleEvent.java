package com.lbfarmer.api.event;

import com.lbfarmer.farmer.Farmer;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/** Fired when a farmer's collecting state is toggled. */
public class FarmerToggleEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Farmer farmer;
    private final Player player;
    private final boolean collecting;

    public FarmerToggleEvent(Farmer farmer,Player player,boolean collecting){
        this.farmer=farmer;this.player=player;this.collecting=collecting;
    }
    /** @return the affected farmer. */
    public Farmer getFarmer(){return farmer;}
    /** @return the player who toggled it. */
    public Player getPlayer(){return player;}
    /** @return the new collecting state. */
    public boolean isCollecting(){return collecting;}
    @Override public @NotNull HandlerList getHandlers(){return HANDLERS;}
    public static @NotNull HandlerList getHandlerList(){return HANDLERS;}
}