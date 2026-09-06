package com.lbfarmer.gui.menus;

import com.lbfarmer.farmer.*;
import com.lbfarmer.gui.GuiManager;
import com.lbfarmer.gui.framework.GuiHolder;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import java.util.*;

/** Owner/member overview: status, fullness, collecting toggle, sell and navigation. */
public final class MainFarmerGui extends GuiHolder {
    private final GuiManager gui; private final Farmer farmer;
    public MainFarmerGui(GuiManager gui,Player viewer,Farmer farmer){super(viewer.getUniqueId());this.gui=gui;this.farmer=farmer;}
    public Map<String,Object> placeholders(){Farmer f=gui.access().current(farmer);FarmerLevel l=f.getLevel();Map<String,Object> map=new HashMap<>();map.put("owner",gui.name(f.getOwnerId()));map.put("level",l.level());map.put("capacity",l.capacity());map.put("amount",f.totalAmount());map.put("fullness",String.format(java.util.Locale.US,"%.1f",f.fullnessPercent()));map.put("region",f.getRegionId().isBlank()?"-":f.getRegionId());map.put("collecting",f.isCollecting()?"ON":"OFF");map.put("earned",String.format(java.util.Locale.US,"%.2f",f.getTotalEarned()));map.put("sold",String.format(java.util.Locale.US,"%,d",f.getItemsSold()));return map;}
    @Override public void onClick(InventoryClickEvent event){Player player=(Player)event.getWhoClicked();gui.runMain(player,farmer,event.getRawSlot());}
    public Farmer farmer(){return farmer;}
}
