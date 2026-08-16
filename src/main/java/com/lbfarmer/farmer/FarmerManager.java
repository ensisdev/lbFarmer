package com.lbfarmer.farmer;

import com.lbfarmer.scheduler.SchedulerAdapter;
import com.lbfarmer.storage.DataStore;
import org.bukkit.plugin.java.JavaPlugin;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

/** Concurrent cache and persistence coordinator for farmers. */
public final class FarmerManager {
    private final JavaPlugin plugin; private final DataStore store; private final SchedulerAdapter scheduler;
    private final ConcurrentMap<UUID,Farmer> cache=new ConcurrentHashMap<>(); private final AtomicBoolean saving=new AtomicBoolean(); private SchedulerAdapter.Task autosave;
    public FarmerManager(JavaPlugin plugin,DataStore store,SchedulerAdapter scheduler){this.plugin=Objects.requireNonNull(plugin);this.store=Objects.requireNonNull(store);this.scheduler=Objects.requireNonNull(scheduler);}
    public Farmer getFarmer(UUID id){return cache.get(id);} public Collection<Farmer> snapshot(){return List.copyOf(cache.values());}
    public List<Farmer> findByOwner(UUID owner){return cache.values().stream().filter(f->f.getOwnerId().equals(owner)).toList();}

    public Farmer createFarmer(UUID owner,UUID world,String worldName,String region,double x,double y,double z,FarmerLevel level){Farmer f=new Farmer(UUID.randomUUID(),owner,world,worldName,region,x,y,z,level,true,Instant.now());f.markDirty();cache.put(f.getId(),f);return f;}
    /** Compatibility creation requires placement context and is therefore unsupported. */ public Farmer createFarmer(UUID owner){throw new IllegalArgumentException("world and location are required");}
    public Farmer remove(UUID id){Farmer removed=cache.remove(id);if(removed!=null)store.delete(id);return removed;}
    public void loadAll(){store.loadAll().forEach(f->cache.put(f.getId(),f));}
    public void markDirty(UUID id){Farmer f=cache.get(id);if(f!=null)f.markDirty();}
    public List<Farmer> dirtySnapshot(){return cache.values().stream().filter(Farmer::isDirty).toList();}
    public void startAutosave(long seconds){if(autosave!=null)autosave.cancel();long ticks=Math.max(20,seconds*20);autosave=scheduler.runAsyncRepeating(this::saveDirty, ticks,ticks);}
    public void saveDirty(){if(!saving.compareAndSet(false,true))return;try{for(Farmer f:dirtySnapshot()){if(!f.clearDirty())continue;try{store.save(f);}catch(RuntimeException e){f.markDirty();plugin.getLogger().severe("Failed saving farmer "+f.getId()+": "+e.getMessage());}}}finally{saving.set(false);}}
    public void saveAll(){cache.values().forEach(Farmer::markDirty);saveDirty();}
    public boolean flushBlocking(long timeout,TimeUnit unit){long end=System.nanoTime()+unit.toNanos(timeout);cache.values().forEach(Farmer::markDirty);while(!saving.compareAndSet(false,true)){if(System.nanoTime()>=end){plugin.getLogger().severe("Timed out waiting for farmer save");return false;}Thread.onSpinWait();}boolean ok=true;try{for(Farmer f:dirtySnapshot())try{store.save(f);f.clearDirty();}catch(RuntimeException e){ok=false;plugin.getLogger().severe("Final save failed for "+f.getId()+": "+e.getMessage());}}finally{saving.set(false);}return ok;}
}
