package com.lbfarmer.api.event;

import com.lbfarmer.farmer.Farmer;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/** Fired when a farmer GUI is opened (extension point for module GUIs). */
public class FarmerGuiOpenEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Farmer farmer;
    private final Player player;
    private final String menu;

    public FarmerGuiOpenEvent(Farmer farmer, Player player, String menu) {
        this.farmer = farmer;
        this.player = player;
        this.menu = menu;
    }

    public Farmer getFarmer() { return farmer; }
    public Player getPlayer() { return player; }
    public String getMenu() { return menu; }
    @Override public @NotNull HandlerList getHandlers() { return HANDLERS; }
    public static @NotNull HandlerList getHandlerList() { return HANDLERS; }
}
