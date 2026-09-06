package com.lbfarmer.gui.menus;

import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.gui.GuiManager;
import com.lbfarmer.gui.framework.GuiHolder;
import org.bukkit.entity.Player;

/** Module list; per-slot toggle buttons are registered by GuiManager.openModules. */
public final class ModulesGui extends GuiHolder {
    private final GuiManager gui; private final Farmer farmer;
    public ModulesGui(GuiManager gui,Player viewer,Farmer farmer){super(viewer.getUniqueId());this.gui=gui;this.farmer=farmer;}
    public Farmer farmer(){return farmer;}
}
