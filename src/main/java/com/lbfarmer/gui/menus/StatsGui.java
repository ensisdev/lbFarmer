package com.lbfarmer.gui.menus;

import com.lbfarmer.farmer.FarmerLevel;
import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.gui.GuiManager;
import com.lbfarmer.gui.framework.GuiHolder;
import org.bukkit.entity.Player;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Minimal editorial history screen: lifetime earnings, sales volume and the next milestone. */
public final class StatsGui extends GuiHolder {
    private final GuiManager gui; private final Farmer farmer;
    public StatsGui(GuiManager gui,Player viewer,Farmer farmer){super(viewer.getUniqueId());this.gui=gui;this.farmer=farmer;}
    public Farmer farmer(){return farmer;}
    public Map<String,Object> placeholders(){Farmer f=gui.access().current(farmer);FarmerLevel level=f.getLevel();String nextLevel="MAX";String nextCapacity="-";String price="-";try{FarmerLevel next=gui.levels().getLevel(level.level()+1);nextLevel=String.valueOf(next.level());nextCapacity=String.valueOf(next.capacity());price=String.format(Locale.US,"%.2f",next.upgradePrice());}catch(IllegalArgumentException ignored){}String displayName=f.getName().isBlank()?gui.name(f.getOwnerId()):f.getName();Map<String,Object> map=new HashMap<>();map.put("farmerName",displayName);map.put("owner",gui.name(f.getOwnerId()));map.put("level",level.level());map.put("amount",f.totalAmount());map.put("capacity",level.capacity());map.put("earned",String.format(Locale.US,"%.2f",f.getTotalEarned()));map.put("sold",String.format(Locale.US,"%,d",f.getItemsSold()));map.put("nextLevel",nextLevel);map.put("nextCapacity",nextCapacity);map.put("price",price);return map;}
}
