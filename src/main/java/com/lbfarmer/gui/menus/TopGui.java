package com.lbfarmer.gui.menus;

import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.farmer.FarmerStats;
import com.lbfarmer.gui.framework.GuiHolder;
import org.bukkit.entity.Player;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Leaderboard of the richest farmers: podium first, then a compact list. */
public final class TopGui extends GuiHolder {
    private final List<Farmer> top; private final int farmerCount;
    public TopGui(Player viewer,FarmerStats stats,int limit){super(viewer.getUniqueId());this.top=stats.topByEarned(limit);this.farmerCount=stats.farmerCount();}
    public List<Farmer> top(){return top;}
    public Map<String,Object> placeholders(){Map<String,Object> map=new HashMap<>();map.put("count",farmerCount);return map;}
}
