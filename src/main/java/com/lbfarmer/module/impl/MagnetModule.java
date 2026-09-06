package com.lbfarmer.module.impl;

import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.module.FarmerModule;
import com.lbfarmer.module.ModuleService;

/**
 * Increases the item collection radius of the farmer. The bonus radius is
 * consumed by the item collect listener; this module only marks the farmer
 * as having the behaviour enabled.
 */
public final class MagnetModule implements FarmerModule {
    @Override public String getId(){return "magnet";}
    @Override public String getDisplayName(){return "Magnet";}
    @Override public void enable(Farmer farmer){}
    @Override public void disable(Farmer farmer){}
    @Override public void tick(Farmer farmer,ModuleService service){}
}
