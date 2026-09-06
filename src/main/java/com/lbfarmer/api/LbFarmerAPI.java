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

    /** Returns farmers bound to a region id (case-insensitive). */
    public List<Farmer> getByRegion(String regionId){
        var farmers=LbFarmerPlugin.getInstance().farmers();
        if(farmers==null||regionId==null)return List.of();
        return farmers.snapshot().stream()
                .filter(f->regionId.equalsIgnoreCase(f.getRegionId()))
                .toList();
    }

    /** O(1) lookup of the farmer occupying a block. */
    public Farmer getAtBlock(UUID worldId,int x,int y,int z){
        var farmers=LbFarmerPlugin.getInstance().farmers();
        return farmers==null?null:farmers.farmerAtBlock(worldId,x,y,z);
    }

    /** Stored amount of one material in a farmer. */
    public long getCollectedItem(Farmer farmer,String material){
        if(farmer==null||material==null)return 0;
        try{return farmer.amount(material);}catch(IllegalArgumentException e){return 0;}
    }

    /** Product upgrade level of one material in a farmer. */
    public int getProductLevel(Farmer farmer,String material){
        if(farmer==null||material==null)return 0;
        try{return farmer.productLevel(material);}catch(IllegalArgumentException e){return 0;}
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