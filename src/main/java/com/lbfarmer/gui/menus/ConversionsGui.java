package com.lbfarmer.gui.menus;

import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.gui.GuiManager;
import com.lbfarmer.gui.framework.GuiHolder;

import java.util.HashMap;
import java.util.Map;

/** Stock conversion list with single/all processing actions. */
public final class ConversionsGui extends GuiHolder {
    private final GuiManager gui;
    private final Farmer farmer;

    public ConversionsGui(GuiManager gui, org.bukkit.entity.Player viewer, Farmer farmer) {
        super(viewer.getUniqueId());
        this.gui = gui;
        this.farmer = farmer;
    }

    public Farmer farmer() { return farmer; }

    @Override public void onClick(org.bukkit.event.inventory.InventoryClickEvent event) {
        gui.runConversions((org.bukkit.entity.Player) event.getWhoClicked(), farmer, event.getRawSlot(),
                event.getClick().isShiftClick());
    }

    public Map<String, Object> placeholders() {
        Map<String, Object> map = new HashMap<>();
        map.put("farmerName", farmer.getName().isBlank() ? gui.name(farmer.getOwnerId()) : farmer.getName());
        return map;
    }
}
