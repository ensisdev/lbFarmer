package com.lbfarmer.gui.menus;

import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.gui.GuiManager;
import com.lbfarmer.gui.framework.GuiHolder;

import java.util.HashMap;
import java.util.Map;

/** Per-product level catalogue with upgrade actions. */
public final class ProductGui extends GuiHolder {
    private final GuiManager gui;
    private final Farmer farmer;
    private final int page;

    public ProductGui(GuiManager gui, org.bukkit.entity.Player viewer, Farmer farmer, int page) {
        super(viewer.getUniqueId());
        this.gui = gui;
        this.farmer = farmer;
        this.page = page;
    }

    public Farmer farmer() { return farmer; }
    public int page() { return page; }

    @Override public void onClick(org.bukkit.event.inventory.InventoryClickEvent event) {
        gui.runProduct((org.bukkit.entity.Player) event.getWhoClicked(), farmer, page, event.getRawSlot());
    }

    public Map<String, Object> placeholders(int totalPages) {
        Map<String, Object> map = new HashMap<>();
        map.put("page", page + 1);
        map.put("totalPages", totalPages);
        map.put("farmerName", farmer.getName().isBlank() ? gui.name(farmer.getOwnerId()) : farmer.getName());
        return map;
    }
}
