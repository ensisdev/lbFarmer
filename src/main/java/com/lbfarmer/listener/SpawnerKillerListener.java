package com.lbfarmer.listener;

import com.lbfarmer.config.ItemConfig;
import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.farmer.FarmerManager;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Objects;

/**
 * Routes drops of spawner-spawned mobs into farmers that have the
 * SpawnerKiller module enabled, within their collect radius.
 */
public final class SpawnerKillerListener implements Listener {
    private final FarmerManager farmers; private final int radius;

    public SpawnerKillerListener(FarmerManager farmers,int radius){
        this.farmers=Objects.requireNonNull(farmers);
        this.radius=Math.max(0,radius);
    }

    @EventHandler(ignoreCancelled=true)
    public void onDeath(EntityDeathEvent event){
        LivingEntity entity=event.getEntity();
        if(entity==null)return;
        try{
            if(!entity.fromMobSpawner())return;
        }catch(Throwable ignored){
            return;
        }
        List<ItemStack> drops=event.getDrops();
        if(drops==null||drops.isEmpty())return;

        Farmer target=null;
        for(Farmer farmer:farmers.snapshot()){
            if(!farmer.isCollecting()||!farmer.hasModule("spawnerkiller"))continue;
            if(!sameWorld(farmer,entity))continue;
            if(distanceSquared(farmer,entity)> (double)radius*radius)continue;
            target=farmer;
            break;
        }
        if(target==null)return;

        long capacity=target.getLevel().capacity();
        for(ItemStack drop:drops){
            long leftover=capacity-target.totalAmount();
            if(leftover<=0)break;
            long accepted=Math.min(drop.getAmount(),leftover);
            if(accepted>0)target.addStock(ItemConfig.normalize(drop.getType().name()),accepted);
        }
        drops.clear();
        event.setDroppedExp(0);
    }

    private boolean sameWorld(Farmer farmer,Entity entity){
        return entity.getWorld()!=null&&farmer.getWorldId().equals(entity.getWorld().getUID());
    }

    private double distanceSquared(Farmer farmer,Entity entity){
        double dx=farmer.getX()-entity.getLocation().getX();
        double dy=farmer.getY()-entity.getLocation().getY();
        double dz=farmer.getZ()-entity.getLocation().getZ();
        return dx*dx+dy*dy+dz*dz;
    }
}