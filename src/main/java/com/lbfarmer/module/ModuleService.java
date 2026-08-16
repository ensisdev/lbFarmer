package com.lbfarmer.module;

import com.lbfarmer.config.ConfigManager;
import com.lbfarmer.config.ItemConfig;
import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.farmer.FarmerManager;
import com.lbfarmer.farmer.SellService;
import com.lbfarmer.scheduler.SchedulerAdapter;
import com.lbfarmer.util.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Periodic automation driver. A single repeating task walks all farmers and
 * invokes each enabled module's {@link FarmerModule#tick} on the region thread
 * owning the farmer, respecting the per-module interval from
 * {@code modules/<id>.yml}.
 */
public final class ModuleService implements AutoCloseable {
    private static final Set<Material> CROPS=Set.of(Material.WHEAT,Material.CARROTS,Material.POTATOES,
            Material.BEETROOTS,Material.NETHER_WART,Material.SWEET_BERRY_BUSH,Material.COCOA);

    private final SchedulerAdapter scheduler; private final FarmerManager farmers; private final ConfigManager configs;
    private final ModuleManager modules; private final SellService sellService;
    private final Map<String,Long> lastTicks=new ConcurrentHashMap<>();
    private SchedulerAdapter.Task task;

    public ModuleService(SchedulerAdapter scheduler,FarmerManager farmers,ConfigManager configs,ModuleManager modules,SellService sellService){
        this.scheduler=Objects.requireNonNull(scheduler); this.farmers=Objects.requireNonNull(farmers);
        this.configs=Objects.requireNonNull(configs); this.modules=Objects.requireNonNull(modules); this.sellService=Objects.requireNonNull(sellService);
    }

    /** Starts the periodic loop. */
    public void start(){
        if(task!=null)return;
        long interval=configs.main().tickIntervalTicks();
        task=scheduler.runAsyncRepeating(this::tickAll,interval,interval);
    }

    private void tickAll(){
        for(Farmer farmer:farmers.snapshot()){
            if(!farmer.isCollecting())continue;
            Location location=locationOf(farmer);
            if(location==null)continue;
            scheduler.runAt(location,()->runModuleTicks(farmer));
        }
    }

    private void runModuleTicks(Farmer farmer){
        long now=System.currentTimeMillis();
        for(FarmerModule module:modules.allModules()){
            if(!farmer.hasModule(module.getId()))continue;
            long intervalSeconds=moduleIntervalSeconds(module.getId());
            if(intervalSeconds<=0)continue;
            String key=farmer.getId()+"."+module.getId();
            Long last=lastTicks.get(key);
            if(last!=null&&now-last<intervalSeconds*1000L)continue;
            lastTicks.put(key,now);
            try{module.tick(farmer,this);}catch(Exception e){Bukkit.getLogger().warning("lbFarmer module tick failed for "+module.getId()+": "+e);}
        }
    }

    private long moduleIntervalSeconds(String id){
        try{return Math.max(1,configs.moduleRaw(id).getLong("interval-seconds",20));}
        catch(Exception e){return 20;}
    }

    /** Location of a farmer, or null if the world is unloaded. */
    public Location locationOf(Farmer farmer){
        World world=Bukkit.getWorld(farmer.getWorldId());
        return world==null?null:new Location(world,farmer.getX(),farmer.getY(),farmer.getZ());
    }

    /** AutoSell action: sells the full storage to the owner (online or offline). */
    public void sellAll(Farmer farmer){
        OfflinePlayer owner=Bukkit.getOfflinePlayer(farmer.getOwnerId());
        sellService.sellAll(owner,farmer).ifPresent(sale->{
            Player online=owner.getPlayer();
            if(online!=null)online.sendMessage(MessageUtil.prefixed(
                "<green>Auto-sold storage for <white>%.2f</white>.</green>".formatted(sale.net()),Map.of()));
        });
    }

    /** AutoHarvest action: harvests mature crops around the farmer into its storage. */
    public void harvest(Farmer farmer){
        Location base=locationOf(farmer);
        if(base==null)return;
        int radius=Math.min(configs.main().collectRadius(),8);
        long capacity=farmer.getLevel().capacity();
        if(farmer.totalAmount()>=capacity)return;
        int cx=base.getBlockX(),cy=base.getBlockY(),cz=base.getBlockZ();
        World world=base.getWorld();
        for(int dx=-radius;dx<=radius&&farmer.totalAmount()<capacity;dx++){
            for(int dz=-radius;dz<=radius&&farmer.totalAmount()<capacity;dz++){
                Block block=world.getBlockAt(cx+dx,cy,cz+dz);
                if(!CROPS.contains(block.getType()))continue;
                BlockState state=block.getState();
                if(!(state instanceof Ageable ageable))continue;
                if(ageable.getAge()<ageable.getMaximumAge())continue;
                Collection<ItemStack> drops=block.getDrops();
                if(drops.isEmpty())continue;
                for(ItemStack drop:drops){
                    long leftover=capacity-farmer.totalAmount();
                    if(leftover<=0)return;
                    long accepted=Math.min(drop.getAmount(),leftover);
                    if(accepted>0)farmer.addStock(ItemConfig.normalize(drop.getType().name()),accepted);
                }
                ageable.setAge(0);
                state.update(true,false);
            }
        }
    }

    @Override public void close(){
        if(task!=null){task.cancel();task=null;}
        lastTicks.clear();
    }
}