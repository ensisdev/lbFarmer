package com.lbfarmer.gui.menus;

import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.gui.GuiManager;
import com.lbfarmer.gui.framework.GuiHolder;

import java.util.HashMap;
import java.util.Map;

/** Farmer appearance editor (entity / baby / profession / glow). */
public final class AppearanceGui extends GuiHolder {
    private final GuiManager gui;
    private final Farmer farmer;

    public AppearanceGui(GuiManager gui, org.bukkit.entity.Player viewer, Farmer farmer) {
        super(viewer.getUniqueId());
        this.gui = gui;
        this.farmer = farmer;
    }

    public Farmer farmer() { return farmer; }
    @Override public void onClick(org.bukkit.event.inventory.InventoryClickEvent event) {
        gui.runAppearance((org.bukkit.entity.Player) event.getWhoClicked(), farmer, event.getRawSlot());
    }
    public Map<String, Object> placeholders() {
        Map<String, Object> map = new HashMap<>();
        Farmer current = gui.access().current(farmer);
        Farmer f = current == null ? farmer : current;
        map.put("entity", f.getEntityType());
        map.put("baby", f.isBaby());
        map.put("profession", f.getProfession());
        map.put("glow", f.isGlowing());
        map.put("glowColor", f.getGlowColor());
        return map;
    }
}
