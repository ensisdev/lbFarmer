package com.lbfarmer.module.impl;

import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.module.FarmerModule;
import com.lbfarmer.module.ModuleService;

/** Compresses stored items into block forms via configured recipes. */
public final class CompactorModule implements FarmerModule {
    @Override public String getId(){return "compactor";}
    @Override public String getDisplayName(){return "Compactor";}
    @Override public void enable(Farmer farmer){}
    @Override public void disable(Farmer farmer){}
    @Override public void tick(Farmer farmer,ModuleService service){service.compact(farmer);}
}
