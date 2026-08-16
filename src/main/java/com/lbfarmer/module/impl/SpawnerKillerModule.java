package com.lbfarmer.module.impl;

import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.module.FarmerModule;
import com.lbfarmer.module.ModuleService;

/**
 * Collects drops from mobs spawned by spawners. The actual drop collection is
 * handled by the entity-death listener; this module only marks the farmer as
 * having the behaviour enabled.
 */
public final class SpawnerKillerModule implements FarmerModule {
    @Override public String getId(){return "spawnerkiller";}
    @Override public String getDisplayName(){return "SpawnerKiller";}
    @Override public void enable(Farmer farmer){}
    @Override public void disable(Farmer farmer){}
    @Override public void tick(Farmer farmer,ModuleService service){}
}