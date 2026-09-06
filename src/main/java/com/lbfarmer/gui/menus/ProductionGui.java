package com.lbfarmer.gui.menus;

import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.farmer.ProductionWindow;
import com.lbfarmer.gui.GuiManager;
import com.lbfarmer.gui.framework.GuiHolder;
import org.bukkit.entity.Player;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Read-only production rate dashboard: items per minute, hour and day over a rolling hour. */
public final class ProductionGui extends GuiHolder {
    private final GuiManager gui; private final Farmer farmer;
    public ProductionGui(GuiManager gui,Player viewer,Farmer farmer){super(viewer.getUniqueId());this.gui=gui;this.farmer=farmer;}
    public Farmer farmer(){return farmer;}
    public Map<String,Object> placeholders(){Farmer f=gui.access().current(farmer);String displayName=f==null?"":f.getName();if(displayName.isBlank()&&f!=null)displayName=gui.name(f.getOwnerId());long now=System.currentTimeMillis();double perMinute=0.0,perHour=0.0,perDay=0.0;long windowTotal=0L;if(f!=null)synchronized(f){ProductionWindow window=f.production();perMinute=window.perMinute(now);perHour=window.perHour(now);perDay=window.perDay(now);windowTotal=window.total();}Map<String,Object> map=new HashMap<>();map.put("farmerName",displayName);map.put("perMinute",String.format(Locale.US,"%.1f",perMinute));map.put("perHour",String.format(Locale.US,"%,.0f",perHour));map.put("perDay",String.format(Locale.US,"%,.0f",perDay));map.put("windowTotal",String.format(Locale.US,"%,d",windowTotal));return map;}
}
