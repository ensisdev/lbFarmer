package com.lbfarmer.module.impl;

import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.module.FarmerModule;
import com.lbfarmer.module.ModuleService;

/** Production tracker module: marker only, rates come from ProductionWindow. */
public final class ProductionModule implements FarmerModule {
    @Override public String getId() { return "production"; }
    @Override public String getDisplayName() { return "Production"; }
    @Override public void enable(Farmer farmer) { }
    @Override public void disable(Farmer farmer) { }
    @Override public void tick(Farmer farmer, ModuleService service) { }
}
