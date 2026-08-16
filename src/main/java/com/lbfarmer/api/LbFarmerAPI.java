package com.lbfarmer.api;

import com.lbfarmer.LbFarmerPlugin;
import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.farmer.FarmerManager;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;

/** Public facade for other plugins integrating with lbFarmer. */
public class LbFarmerAPI {
    /** Looks up a farmer by id. */
    public Farmer getFarmer(UUID id){
        var farmers=LbFarmerPlugin.getInstance().farmers();
        return farmers==null?null:farmers.getFarmer(id);
    }

    /** Returns all farmers owned by a player. */
    public List<Farmer> getFarmersOf(UUID owner){
        var farmers=LbFarmerPlugin.getInstance().farmers();
        return farmers==null?List.of():farmers.findByOwner(owner);
    }

    /** Returns the farmer manager. */
    public FarmerManager farmers(){
        return LbFarmerPlugin.getInstance().farmers();
    }

    /** Opens the primary farmer menu for a player. */
    public void openMainMenu(Player player,Farmer farmer){
        var gui=LbFarmerPlugin.getInstance().gui();
        if(gui!=null&&farmer!=null)gui.openMain(player,farmer);
    }

    /** Opens the purchase confirmation menu for a player. */
    public void openBuyMenu(Player player){
        var gui=LbFarmerPlugin.getInstance().gui();
        if(gui!=null)gui.openBuy(player);
    }
}