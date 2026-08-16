package com.lbfarmer.gui.menus;

import com.lbfarmer.farmer.*;
import com.lbfarmer.gui.GuiManager;
import com.lbfarmer.gui.framework.GuiHolder;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import java.util.*;

/** Paginated member list with owner-only remove/role-cycle actions. */
public final class UsersGui extends GuiHolder {
    private final GuiManager gui; private final Farmer farmer; private final int page; private final List<FarmerUser> members;
    public UsersGui(GuiManager gui,Player viewer,Farmer farmer,int page){super(viewer.getUniqueId());this.gui=gui;this.farmer=farmer;this.page=Math.max(0,page);List<FarmerUser> list=new ArrayList<>(gui.access().current(farmer).getUsers().values());list.sort(Comparator.comparingInt((FarmerUser u)->u.role().ordinal()).reversed().thenComparing(u->gui.name(u.playerId())));this.members=List.copyOf(list);}
    public int page(){return page;} public Farmer farmer(){return farmer;} public List<FarmerUser> members(){return members;}
    public Map<String,Object> placeholders(int totalPages){Map<String,Object> map=new HashMap<>();map.put("page",page+1);map.put("pages",Math.max(1,totalPages));map.put("amount",members.size());map.put("owner",gui.name(farmer.getOwnerId()));return map;}
    @Override public void onClick(InventoryClickEvent event){gui.runUsers((Player)event.getWhoClicked(),farmer,page,event.getRawSlot());}
}
