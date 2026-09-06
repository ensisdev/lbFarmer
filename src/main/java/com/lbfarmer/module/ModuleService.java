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
import org.bukkit.block.Container;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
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
    private static final Set<Material> DEPOSIT_CONTAINERS=Set.of(Material.CHEST,Material.TRAPPED_CHEST,Material.HOPPER,Material.BARREL);

    /** A single compaction recipe parsed from modules/compactor.yml. */
    public record CompactRecipe(String input,int inputAmount,String output,int outputAmount){}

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
            if(farmer.getEnabledModules().isEmpty())continue;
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
        java.util.Set<Material> targets=harvestTargets();
        int cx=base.getBlockX(),cy=base.getBlockY(),cz=base.getBlockZ();
        World world=base.getWorld();
        for(int dx=-radius;dx<=radius&&farmer.totalAmount()<capacity;dx++){
            for(int dz=-radius;dz<=radius&&farmer.totalAmount()<capacity;dz++){
                Block block=world.getBlockAt(cx+dx,cy,cz+dz);
                if(!targets.contains(block.getType()))continue;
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

    private java.util.Set<Material> harvestTargets(){
        try{
            List<String> items=configs.moduleRaw("autoharvest").getStringList("items");
            if(items!=null&&!items.isEmpty()){
                java.util.Set<Material> out=java.util.EnumSet.noneOf(Material.class);
                for(String raw:items){Material m=Material.matchMaterial(raw);if(m!=null)out.add(m);}
                if(!out.isEmpty())return out;
            }
        }catch(Exception ignored){}
        return CROPS;
    }

    /**
     * AutoDeposit action: pipes stored items into the nearest container block.
     * Uses an atomic withdraw → deposit → restore flow: the stock is first
     * withdrawn atomically via {@link Farmer#takeStock} before the container
     * snapshot is touched, so concurrent consumers (e.g. a GUI sale on another
     * region thread) can no longer spend the same items twice. Amounts that do
     * not fit into the container, or a failed container persist, are given
     * back via {@link Farmer#restoreStock}, so nothing is ever lost.
     */
    public void deposit(Farmer farmer){
        Location base=locationOf(farmer);
        if(base==null)return;
        Map<String,Long> stock=farmer.getStock();
        if(stock.isEmpty())return;
        Map<String,Long> request=new LinkedHashMap<>();
        for(Map.Entry<String,Long> entry:stock.entrySet()){
            Material material=Material.matchMaterial(entry.getKey());
            if(material==null||!material.isItem())continue;
            request.put(entry.getKey(),entry.getValue());
        }
        if(request.isEmpty())return;
        Map<String,Long> taken=farmer.takeStock(request);
        if(taken.isEmpty())return;
        Container container=findContainer(base,depositRadius());
        if(container==null){
            farmer.restoreStock(taken);
            return;
        }
        Inventory inventory=container.getInventory();
        Map<String,Long> leftover=new LinkedHashMap<>();
        long acceptedTotal=0;
        for(Map.Entry<String,Long> entry:taken.entrySet()){
            Material material=Material.matchMaterial(entry.getKey());
            if(material==null||!material.isItem()){
                leftover.merge(entry.getKey(),entry.getValue(),Long::sum);
                continue;
            }
            long remaining=entry.getValue();
            while(remaining>0){
                int chunk=(int)Math.min(remaining,material.getMaxStackSize());
                Map<Integer,ItemStack> notFit=inventory.addItem(new ItemStack(material,chunk));
                int accepted=chunk-notFit.values().stream().mapToInt(ItemStack::getAmount).sum();
                if(accepted<=0){
                    leftover.merge(entry.getKey(),remaining,Long::sum);
                    break;
                }
                acceptedTotal+=accepted;
                remaining-=accepted;
            }
        }
        if(acceptedTotal==0){
            farmer.restoreStock(taken);
            return;
        }
        if(!container.update(true,false)){
            farmer.restoreStock(taken);
            return;
        }
        if(!leftover.isEmpty())farmer.restoreStock(leftover);
    }

    private int depositRadius(){
        try{return Math.max(1,configs.moduleRaw("autodeposit").getInt("search-radius",2));}
        catch(Exception e){return 2;}
    }

    /** Nearest deposit container block state within the radius, or null if none was found. */
    private Container findContainer(Location base,int radius){
        World world=base.getWorld();
        int cx=base.getBlockX(),cy=base.getBlockY(),cz=base.getBlockZ();
        for(int dx=-radius;dx<=radius;dx++)for(int dy=-radius;dy<=radius;dy++)for(int dz=-radius;dz<=radius;dz++){
            Block block=world.getBlockAt(cx+dx,cy+dy,cz+dz);
            if(!DEPOSIT_CONTAINERS.contains(block.getType()))continue;
            if(block.getState() instanceof Container container)return container;
        }
        return null;
    }

    /** Compactor action: compresses stored items via configured recipes. */
    public void compact(Farmer farmer){
        for(CompactRecipe recipe:compactRecipes()){
            if(recipe.input().equals(recipe.output()))continue;
            while(farmer.amount(recipe.input())>=recipe.inputAmount()){
                long removed=farmer.removeStock(recipe.input(),recipe.inputAmount());
                if(removed<recipe.inputAmount()){
                    if(removed>0)farmer.restoreStock(Map.of(recipe.input(),removed));
                    break;
                }
                long added=farmer.addStock(recipe.output(),recipe.outputAmount());
                if(added<recipe.outputAmount()){
                    if(added>0)farmer.removeStock(recipe.output(),added);
                    farmer.restoreStock(Map.of(recipe.input(),removed));
                    break;
                }
            }
        }
    }

    private List<CompactRecipe> compactRecipes(){
        try{
            List<CompactRecipe> recipes=new ArrayList<>();
            for(Map<?,?> map:configs.moduleRaw("compactor").getMapList("recipes")){
                try{
                    Object inputRaw=map.get("input"),outputRaw=map.get("output");
                    String input=ItemConfig.normalize(String.valueOf(inputRaw==null?"":inputRaw));
                    String output=ItemConfig.normalize(String.valueOf(outputRaw==null?"":outputRaw));
                    int in=recipeAmount(map.get("input-amount")),out=recipeAmount(map.get("output-amount"));
                    if(in<=0||out<=0)continue;
                    if(Material.matchMaterial(input)==null||Material.matchMaterial(output)==null)continue;
                    recipes.add(new CompactRecipe(input,in,output,out));
                }catch(Exception ignored){/* skip malformed recipe entry */}
            }
            return recipes;
        }catch(Exception e){return List.of();}
    }

    private static int recipeAmount(Object value){
        if(value instanceof Number number)return number.intValue();
        try{return Integer.parseInt(String.valueOf(value));}catch(Exception e){return 0;}
    }

    @Override public void close(){
        if(task!=null){task.cancel();task=null;}
        lastTicks.clear();
    }

    /** Drops cached tick timestamps for a removed farmer. */
    public void clearFarmer(UUID farmerId){
        if(farmerId==null)return;
        String prefix=farmerId+".";
        lastTicks.keySet().removeIf(key->key.startsWith(prefix));
    }
}