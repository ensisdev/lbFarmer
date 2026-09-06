package com.lbfarmer.gui.menus;

import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.gui.GuiManager;
import com.lbfarmer.gui.framework.GuiHolder;

import java.util.HashMap;
import java.util.Map;

/** Rank permission matrix viewer. */
public final class PermissionsGui extends GuiHolder {
    private final GuiManager gui;
    private final Farmer farmer;

    public PermissionsGui(GuiManager gui, org.bukkit.entity.Player viewer, Farmer farmer) {
        super(viewer.getUniqueId());
        this.gui = gui;
        this.farmer = farmer;
    }

    public Farmer farmer() { return farmer; }
    @Override public void onClick(org.bukkit.event.inventory.InventoryClickEvent event) {
        gui.runPermissions((org.bukkit.entity.Player) event.getWhoClicked(), farmer, event.getRawSlot());
    }
    public Map<String, Object> placeholders() {
        Map<String, Object> map = new HashMap<>();
        map.put("farmerName", farmer.getName().isBlank() ? gui.name(farmer.getOwnerId()) : farmer.getName());
        return map;
    }
}
