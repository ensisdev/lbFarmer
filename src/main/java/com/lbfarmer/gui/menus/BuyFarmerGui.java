package com.lbfarmer.gui.menus;

import com.lbfarmer.gui.GuiManager;
import com.lbfarmer.gui.framework.GuiHolder;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import java.util.*;

/** Confirmation menu that fail-closed authorizes a region and charges the economy. */
public final class BuyFarmerGui extends GuiHolder {
    private final GuiManager gui; private final String region; private final double price;
    public BuyFarmerGui(GuiManager gui,Player viewer,String region,double price){super(viewer.getUniqueId());this.gui=gui;this.region=region;this.price=price;}
    public Map<String,Object> placeholders(){Map<String,Object> map=new HashMap<>();map.put("price",String.format(java.util.Locale.US,"%.2f",price));map.put("region",region==null||region.isBlank()?"-":region);return map;}
    public String region(){return region;} public double price(){return price;}
    @Override public void onClick(InventoryClickEvent event){gui.runBuy((Player)event.getWhoClicked(),region,price,event.getRawSlot());}
}
