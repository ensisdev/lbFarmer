package com.lbfarmer.farmer;

import com.lbfarmer.scheduler.SchedulerAdapter;
import com.lbfarmer.storage.DataStore;
import org.bukkit.plugin.java.JavaPlugin;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/** Concurrent cache and persistence coordinator for farmers. */
public final class FarmerManager {
    private final JavaPlugin plugin; private final DataStore store; private final SchedulerAdapter scheduler;
    private final ConcurrentMap<UUID,Farmer> cache=new ConcurrentHashMap<>(); private final AtomicBoolean saving=new AtomicBoolean(); private SchedulerAdapter.Task autosave;
    /** Spatial index: world UID -> chunk key -> farmers whose block falls in that chunk. */
    private final Map<UUID,Map<Long,List<Farmer>>> chunkIndex=new ConcurrentHashMap<>();
    /** Spatial index: world UID -> packed block key -> farmer occupying that block. */
    private final Map<UUID,Map<Long,Farmer>> blockIndex=new ConcurrentHashMap<>();
    private volatile Consumer<UUID> removalListener;
    public FarmerManager(JavaPlugin plugin,DataStore store,SchedulerAdapter scheduler){this.plugin=Objects.requireNonNull(plugin);this.store=Objects.requireNonNull(store);this.scheduler=Objects.requireNonNull(scheduler);}
    public Farmer getFarmer(UUID id){return id==null?null:cache.get(id);} public Collection<Farmer> snapshot(){return List.copyOf(cache.values());}
    /** Live weakly-consistent view of cached farmers; no per-call allocation. */
    public Collection<Farmer> values(){return cache.values();}
    public List<Farmer> findByOwner(UUID owner){return cache.values().stream().filter(f->f.getOwnerId().equals(owner)).toList();}

    public Farmer createFarmer(UUID owner,UUID world,String worldName,String region,double x,double y,double z,FarmerLevel level){Farmer f=new Farmer(UUID.randomUUID(),owner,world,worldName,region,x,y,z,level,true,Instant.now());f.markDirty();cache.put(f.getId(),f);index(f);return f;}
    /** Compatibility creation requires placement context and is therefore unsupported. */ public Farmer createFarmer(UUID owner){throw new IllegalArgumentException("world and location are required");}
    public Farmer remove(UUID id){if(id==null)return null;Farmer removed=cache.remove(id);if(removed!=null){unindex(removed);Consumer<UUID> listener=removalListener;if(listener!=null)listener.accept(id);store.delete(id);}return removed;}
    public void loadAll(){cache.clear();chunkIndex.clear();blockIndex.clear();store.loadAll().forEach(f->{cache.put(f.getId(),f);index(f);});}
    /** Registers a callback invoked with the farmer id whenever a farmer is removed. */
    public void setRemovalListener(Consumer<UUID> listener){this.removalListener=listener;}

    /** Relocates a farmer and keeps the spatial indexes consistent. */
    public void relocateFarmer(Farmer farmer,UUID worldUid,String worldName,String region,double x,double y,double z){
        if(farmer==null)return;
        synchronized(farmer){unindex(farmer);farmer.relocate(worldUid,worldName,region,x,y,z);index(farmer);}
    }
    /** Farmers whose chunk lies within {@code chunkRadius} chunks of the given chunk, in the given world. */
    public List<Farmer> farmersNearChunk(UUID worldUid,int chunkX,int chunkZ,int chunkRadius){
        if(worldUid==null||chunkRadius<0)return List.of();
        Map<Long,List<Farmer>> chunks=chunkIndex.get(worldUid);
        if(chunks==null||chunks.isEmpty())return List.of();
        List<Farmer> result=new ArrayList<>();
        for(int cx=chunkX-chunkRadius;cx<=chunkX+chunkRadius;cx++){
            for(int cz=chunkZ-chunkRadius;cz<=chunkZ+chunkRadius;cz++){
                List<Farmer> bucket=chunks.get(chunkKey(cx,cz));
                if(bucket!=null)result.addAll(bucket);
            }
        }
        return result;
    }
    /** O(1) lookup of the farmer occupying the given block, or null. */
    public Farmer farmerAtBlock(UUID worldUid,int x,int y,int z){
        if(worldUid==null)return null;
        Map<Long,Farmer> blocks=blockIndex.get(worldUid);
        return blocks==null?null:blocks.get(blockKey(x,y,z));
    }
    private void index(Farmer f){
        chunkIndex.computeIfAbsent(f.getWorldId(),k->new ConcurrentHashMap<>())
                .computeIfAbsent(chunkKey(floorChunk(f.getX()),floorChunk(f.getZ())),k->new CopyOnWriteArrayList<>())
                .add(f);
        blockIndex.computeIfAbsent(f.getWorldId(),k->new ConcurrentHashMap<>())
                .put(blockKey((int)Math.floor(f.getX()),(int)Math.floor(f.getY()),(int)Math.floor(f.getZ())),f);
    }
    private void unindex(Farmer f){
        Map<Long,List<Farmer>> chunks=chunkIndex.get(f.getWorldId());
        if(chunks!=null){
            List<Farmer> bucket=chunks.get(chunkKey(floorChunk(f.getX()),floorChunk(f.getZ())));
            if(bucket!=null)bucket.remove(f);
        }
        Map<Long,Farmer> blocks=blockIndex.get(f.getWorldId());
        if(blocks!=null)blocks.remove(blockKey((int)Math.floor(f.getX()),(int)Math.floor(f.getY()),(int)Math.floor(f.getZ())),f);
    }
    private static int floorChunk(double block){return (int)Math.floor(block)>>4;}
    private static long chunkKey(int cx,int cz){return ((long)cx<<32)^(cz&0xFFFFFFFFL);}
    private static long blockKey(int x,int y,int z){return ((long)(x&0x3FFFFFF)<<38)|((long)(z&0x3FFFFFF)<<12)|(long)(y&0xFFF);}
    public void markDirty(UUID id){if(id==null)return;Farmer f=cache.get(id);if(f!=null)f.markDirty();}
    public List<Farmer> dirtySnapshot(){return cache.values().stream().filter(Farmer::isDirty).toList();}
    public void startAutosave(long seconds){if(seconds<0)throw new IllegalArgumentException("autosave interval must be non-negative");if(autosave!=null)autosave.cancel();long ticks=Math.max(20,seconds*20);autosave=scheduler.runAsyncRepeating(this::saveDirty, ticks,ticks);}
    public void saveDirty(){if(!saving.compareAndSet(false,true))return;try{for(Farmer f:dirtySnapshot()){if(!f.clearDirty())continue;try{store.save(f);}catch(RuntimeException e){f.markDirty();plugin.getLogger().severe("Failed saving farmer "+f.getId()+": "+e.getMessage());}}}finally{saving.set(false);}}
    public void saveAll(){cache.values().forEach(Farmer::markDirty);saveDirty();}
    public boolean flushBlocking(long timeout,TimeUnit unit){long end=System.nanoTime()+unit.toNanos(timeout);while(saving.get()||!dirtySnapshot().isEmpty()){if(System.nanoTime()>=end){plugin.getLogger().severe("Timed out waiting for farmer save");return false;}try{Thread.sleep(1);}catch(InterruptedException e){Thread.currentThread().interrupt();return false;}}return true;}
}
