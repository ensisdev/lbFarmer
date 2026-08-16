package com.lbfarmer.gui.menus;

import com.lbfarmer.farmer.*;
import com.lbfarmer.gui.GuiManager;
import com.lbfarmer.gui.framework.GuiHolder;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import java.util.*;

/** Owner management: level/capacity, upgrade, collecting toggle, delete/return. */
public final class ManageFarmerGui extends GuiHolder {
    private final GuiManager gui; private final Farmer farmer; private final boolean confirmDelete;
    public ManageFarmerGui(GuiManager gui,Player viewer,Farmer farmer,boolean confirmDelete){super(viewer.getUniqueId());this.gui=gui;this.farmer=farmer;this.confirmDelete=confirmDelete;}
    public boolean confirmDelete(){return confirmDelete;} public Farmer farmer(){return farmer;}
    public Map<String,Object> placeholders(){Farmer f=gui.access().current(farmer);FarmerLevel l=f.getLevel();String next;try{next=String.valueOf(gui.levels().getLevel(l.level()+1).level());}catch(IllegalArgumentException e){next="MAX";}Map<String,Object> map=new HashMap<>();map.put("level",l.level());map.put("nextLevel",next);map.put("capacity",l.capacity());map.put("amount",f.totalAmount());map.put("price",String.format(java.util.Locale.US,"%.2f",l.upgradePrice()));map.put("tax",String.format(java.util.Locale.US,"%.0f",l.taxRate()*100));map.put("collecting",f.isCollecting()?"ON":"OFF");return map;}
    @Override public void onClick(InventoryClickEvent event){gui.runManage((Player)event.getWhoClicked(),farmer,confirmDelete,event.getRawSlot());}
}
