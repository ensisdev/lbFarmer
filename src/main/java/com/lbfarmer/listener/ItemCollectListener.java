package com.lbfarmer.listener;

import com.lbfarmer.api.event.FarmerStorageFullEvent;
import com.lbfarmer.config.ConfigManager;
import com.lbfarmer.config.ItemConfig;
import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.farmer.FarmerManager;
import com.lbfarmer.hook.HookManager;
import com.lbfarmer.hook.region.RegionHook;
import com.lbfarmer.util.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Routes dropped items near a collecting farmer into its storage. Items are
 * only collected inside the farmer's own region when a region provider is
 * active. A throttled {@link FarmerStorageFullEvent} is fired when storage
 * becomes full.
 */
public final class ItemCollectListener implements Listener {
    private static final long FULL_NOTIFY_COOLDOWN_MS=5000L;

    private final FarmerManager farmers; private final HookManager hooks; private final ConfigManager configs;

    public ItemCollectListener(FarmerManager farmers,HookManager hooks,ConfigManager configs){
        this.farmers=Objects.requireNonNull(farmers); this.hooks=Objects.requireNonNull(hooks); this.configs=Objects.requireNonNull(configs);
    }

    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=false)
    public void onItemSpawn(ItemSpawnEvent event){
        Item item=event.getEntity();
        if(item==null)return;
        Farmer target=null;
        for(Farmer farmer:farmers.snapshot()){
            if(!farmer.isCollecting())continue;
            if(!sameWorld(farmer,item))continue;
            if(distanceSquared(farmer,item)> (double)radius()*radius())continue;
            if(!regionMatches(farmer,item.getLocation()))continue;
            target=farmer;
            break;
        }
        if(target==null)return;

        ItemStack stack=item.getItemStack();
        if(stack==null||stack.getType().isAir())return;
        long capacity=target.getLevel().capacity();
        long leftover=capacity-target.totalAmount();
        if(leftover<=0){
            fireStorageFull(target);
            return;
        }
        long accepted=Math.min(stack.getAmount(),leftover);
        if(accepted<=0)return;
        target.addStock(ItemConfig.normalize(stack.getType().name()),accepted);
        stack.setAmount(stack.getAmount()-(int)accepted);
        if(stack.getAmount()<=0)event.setCancelled(true);
        else item.setItemStack(stack);
        if(leftover==accepted)fireStorageFull(target);
    }

    private boolean regionMatches(Farmer farmer,Location location){
        Optional<RegionHook> region=hooks.region();
        if(region.isEmpty()||!region.get().isAvailable())return true;
        if(farmer.getRegionId().isBlank())return false;
        return region.get().regionId(location).map(id->id.equalsIgnoreCase(farmer.getRegionId())).orElse(false);
    }

    private void fireStorageFull(Farmer farmer){
        long now=System.currentTimeMillis();
        if(now-farmer.getLastFullNotifiedAt()<FULL_NOTIFY_COOLDOWN_MS)return;
        farmer.setLastFullNotifiedAt(now);
        Bukkit.getPluginManager().callEvent(new FarmerStorageFullEvent(farmer));
        Player owner=Bukkit.getPlayer(farmer.getOwnerId());
        if(owner!=null)owner.sendMessage(MessageUtil.prefixed(configs.lang().get("farmer.full"),Map.of()));
    }

    private int radius(){
        return Math.max(0,configs.main().collectRadius());
    }

    private boolean sameWorld(Farmer farmer,Item item){
        return item.getWorld()!=null&&farmer.getWorldId().equals(item.getWorld().getUID());
    }

    private double distanceSquared(Farmer farmer,Item item){
        double dx=farmer.getX()-item.getLocation().getX();
        double dy=farmer.getY()-item.getLocation().getY();
        double dz=farmer.getZ()-item.getLocation().getZ();
        return dx*dx+dy*dy+dz*dz;
    }
}