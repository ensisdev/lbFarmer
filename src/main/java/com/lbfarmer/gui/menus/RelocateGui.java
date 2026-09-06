package com.lbfarmer.gui.menus;

import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.gui.GuiManager;
import com.lbfarmer.gui.framework.GuiHolder;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import java.util.Objects;

/** Relocate confirmation holder bound to the farmer owner. */
public final class RelocateGui extends GuiHolder {
    private final GuiManager gui; private final Farmer farmer;
    public RelocateGui(GuiManager gui,Farmer farmer){super(farmer.getOwnerId());this.gui=Objects.requireNonNull(gui);this.farmer=Objects.requireNonNull(farmer);}
    @Override public void onClick(InventoryClickEvent event){gui.runRelocateConfirm((Player)event.getWhoClicked(),farmer,event.getRawSlot());}
}
