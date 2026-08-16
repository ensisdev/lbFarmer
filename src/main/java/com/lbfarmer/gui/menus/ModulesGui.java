package com.lbfarmer.gui.menus;

import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.gui.GuiManager;
import com.lbfarmer.gui.framework.GuiHolder;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

/** Read-only view of known modules; enabling arrives in a later step. */
public final class ModulesGui extends GuiHolder {
    private final GuiManager gui; private final Farmer farmer;
    public ModulesGui(GuiManager gui,Player viewer,Farmer farmer){super(viewer.getUniqueId());this.gui=gui;this.farmer=farmer;}
    public Farmer farmer(){return farmer;}
    @Override public void onClick(InventoryClickEvent event){gui.runModules((Player)event.getWhoClicked(),farmer,event.getRawSlot());}
}
