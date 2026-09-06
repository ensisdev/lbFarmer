package com.lbfarmer.module.impl;

import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.module.FarmerModule;
import com.lbfarmer.module.ModuleService;

/** XP collector module: marker only, collection happens in XpCollectListener. */
public final class XpCollectorModule implements FarmerModule {
    @Override public String getId() { return "xpcollector"; }
    @Override public String getDisplayName() { return "XP Collector"; }
    @Override public void enable(Farmer farmer) { }
    @Override public void disable(Farmer farmer) { }
    @Override public void tick(Farmer farmer, ModuleService service) { }
}
