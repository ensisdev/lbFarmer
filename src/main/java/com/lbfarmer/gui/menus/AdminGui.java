package com.lbfarmer.gui.menus;

import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.gui.GuiManager;
import com.lbfarmer.gui.framework.GuiHolder;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Paginated admin console listing every farmer with teleport and delete actions. */
public class AdminGui extends GuiHolder {
    private final GuiManager gui; private final List<Farmer> farmers; private final int page; private final UUID confirmId;
    public AdminGui(GuiManager gui,Player viewer,List<Farmer> farmers,int page,UUID confirmId){super(viewer.getUniqueId());this.gui=gui;this.farmers=farmers;this.page=page;this.confirmId=confirmId;}
    public int getPage(){return page;}
    public List<Farmer> getFarmers(){return farmers;}
    public UUID getConfirmId(){return confirmId;}
    public Map<String,String> placeholders(int totalPages){return Map.of("page",String.valueOf(page+1),"totalPages",String.valueOf(totalPages),"count",String.valueOf(farmers.size()));}
}
