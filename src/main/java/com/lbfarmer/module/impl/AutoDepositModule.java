package com.lbfarmer.module.impl;

import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.module.FarmerModule;
import com.lbfarmer.module.ModuleService;

/** Pipes stored items into a nearby chest, hopper or barrel. */
public final class AutoDepositModule implements FarmerModule {
    @Override public String getId(){return "autodeposit";}
    @Override public String getDisplayName(){return "AutoDeposit";}
    @Override public void enable(Farmer farmer){}
    @Override public void disable(Farmer farmer){}
    @Override public void tick(Farmer farmer,ModuleService service){service.deposit(farmer);}
}
