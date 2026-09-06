package com.lbfarmer.api.event;

import com.lbfarmer.farmer.Farmer;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.jetbrains.annotations.NotNull;

/**
 * Fired before a dropped item is collected into farmer storage
 * (Farmer-v6 FarmerItemCollectEvent parity). Cancel to skip the item,
 * or adjust the amount to take a partial stack.
 */
public class FarmerItemCollectEvent extends Event implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Farmer farmer;
    private final String material;
    private final ItemSpawnEvent spawnEvent;
    private long amount;
    private boolean cancelled;

    public FarmerItemCollectEvent(Farmer farmer, String material, long amount, ItemSpawnEvent spawnEvent) {
        this.farmer = farmer;
        this.material = material;
        this.amount = Math.max(0, amount);
        this.spawnEvent = spawnEvent;
    }

    public Farmer getFarmer() { return farmer; }
    public String getMaterial() { return material; }
    public long getAmount() { return amount; }
    public void setAmount(long amount) { this.amount = Math.max(0, amount); }
    public ItemSpawnEvent getSpawnEvent() { return spawnEvent; }
    @Override public boolean isCancelled() { return cancelled; }
    @Override public void setCancelled(boolean cancel) { this.cancelled = cancel; }
    @Override public @NotNull HandlerList getHandlers() { return HANDLERS; }
    public static @NotNull HandlerList getHandlerList() { return HANDLERS; }
}
