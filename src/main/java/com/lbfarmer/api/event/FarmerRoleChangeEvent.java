package com.lbfarmer.api.event;

import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.farmer.FarmerRole;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import java.util.UUID;

/** Fired when a user's role within a farmer changes (invite, promote, demote). */
public class FarmerRoleChangeEvent extends Event implements Cancellable {
    private static final HandlerList HANDLERS=new HandlerList();
    private final Farmer farmer;
    private final UUID target;
    private final FarmerRole oldRole;
    private final FarmerRole newRole;
    private final UUID changedBy;
    private boolean cancelled;

    public FarmerRoleChangeEvent(Farmer farmer,UUID target,FarmerRole oldRole,FarmerRole newRole,UUID changedBy){
        this.farmer=farmer;this.target=target;this.oldRole=oldRole;this.newRole=newRole;this.changedBy=changedBy;
    }

    public Farmer getFarmer(){return farmer;}
    public UUID getTarget(){return target;}
    /** @return the previous role, or null when the user is newly invited. */
    public @Nullable FarmerRole getOldRole(){return oldRole;}
    public FarmerRole getNewRole(){return newRole;}
    public UUID getChangedBy(){return changedBy;}

    @Override public boolean isCancelled(){return cancelled;}
    @Override public void setCancelled(boolean cancelled){this.cancelled=cancelled;}
    @Override public @NotNull HandlerList getHandlers(){return HANDLERS;}
    public static @NotNull HandlerList getHandlerList(){return HANDLERS;}
}
