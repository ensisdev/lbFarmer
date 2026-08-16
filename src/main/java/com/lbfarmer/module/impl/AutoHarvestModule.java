package com.lbfarmer.module.impl;

import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.module.FarmerModule;
import com.lbfarmer.module.ModuleService;

/** Automatically harvests mature crops around the farmer into its storage. */
public final class AutoHarvestModule implements FarmerModule {
    @Override public String getId(){return "autoharvest";}
    @Override public String getDisplayName(){return "AutoHarvest";}
    @Override public void enable(Farmer farmer){}
    @Override public void disable(Farmer farmer){}
    @Override public void tick(Farmer farmer,ModuleService service){
        service.harvest(farmer);
    }
}