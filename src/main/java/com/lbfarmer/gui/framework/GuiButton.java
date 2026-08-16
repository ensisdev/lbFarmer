package com.lbfarmer.gui.framework;

import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import java.util.function.Consumer;

/** Immutable clickable GUI item. */
public final class GuiButton {
    private final int slot; private final ItemStack icon; private final Consumer<InventoryClickEvent> action;
    public GuiButton(int slot,ItemStack icon,Consumer<InventoryClickEvent> action){if(slot<0||slot>53)throw new IllegalArgumentException("slot");this.slot=slot;this.icon=icon==null?new ItemStack(org.bukkit.Material.AIR):icon.clone();this.action=action==null?e->{}:action;}
    public int getSlot(){return slot;} public ItemStack getIcon(){return icon.clone();} public void handle(InventoryClickEvent event){action.accept(event);}
}
