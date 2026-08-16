package com.lbfarmer.module.impl;

import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.module.FarmerModule;
import com.lbfarmer.module.ModuleService;

/** Automatically sells the storage the moment it becomes full. */
public final class AutoSellModule implements FarmerModule {
    @Override public String getId(){return "autosell";}
    @Override public String getDisplayName(){return "AutoSell";}
    @Override public void enable(Farmer farmer){}
    @Override public void disable(Farmer farmer){}
    @Override public void tick(Farmer farmer,ModuleService service){
        if(farmer.totalAmount()>=farmer.getLevel().capacity())service.sellAll(farmer);
    }
}