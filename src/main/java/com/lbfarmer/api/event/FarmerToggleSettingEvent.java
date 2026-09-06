package com.lbfarmer.api.event;

import com.lbfarmer.farmer.Farmer;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/** Fired when a farmer module/setting is toggled (cancellable), ported from uxmFarmer. */
public class FarmerToggleSettingEvent extends Event implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Farmer farmer;
    private final Player player;
    private final String setting;
    private final boolean enabled;
    private boolean cancelled;

    public FarmerToggleSettingEvent(Farmer farmer, Player player, String setting, boolean enabled) {
        this.farmer = farmer;
        this.player = player;
        this.setting = setting;
        this.enabled = enabled;
    }

    public Farmer getFarmer() { return farmer; }
    public Player getPlayer() { return player; }
    public String getSetting() { return setting; }
    public boolean isEnabled() { return enabled; }
    @Override public boolean isCancelled() { return cancelled; }
    @Override public void setCancelled(boolean cancel) { this.cancelled = cancel; }
    @Override public @NotNull HandlerList getHandlers() { return HANDLERS; }
    public static @NotNull HandlerList getHandlerList() { return HANDLERS; }
}
