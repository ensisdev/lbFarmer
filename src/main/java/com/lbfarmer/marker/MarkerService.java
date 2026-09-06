package com.lbfarmer.marker;

import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.hook.hologram.HologramHook;
import com.lbfarmer.scheduler.SchedulerAdapter;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Shows a farmer marker above its position through the hologram provider
 * (Paper's built-in TextDisplay). The marker is created when a farmer is
 * bought and refreshed when it levels up or is otherwise changed.
 */
public final class MarkerService implements AutoCloseable {
    private final HologramHook holograms; private final SchedulerAdapter scheduler;
    private final ConcurrentMap<UUID,Boolean> created=new ConcurrentHashMap<>();
    private volatile com.lbfarmer.config.HologramConfig hologramConfig;

    public MarkerService(HologramHook holograms,SchedulerAdapter scheduler){
        this.holograms=holograms; this.scheduler=Objects.requireNonNull(scheduler);
    }

    public void setHologramConfig(com.lbfarmer.config.HologramConfig config){this.hologramConfig=config;}

    public boolean available(){return holograms!=null;}

    public void create(Farmer farmer){
        if(holograms==null||farmer==null)return;
        Location location=locationOf(farmer);
        if(location==null)return;
        scheduler.runAt(location,()->{
            boolean ok=holograms.create(id(farmer),location,lines(farmer));
            if(ok)created.put(farmer.getId(),true);
        });
    }

    public void update(Farmer farmer){
        if(holograms==null||farmer==null)return;
        Location location=locationOf(farmer);
        if(location==null)return;
        scheduler.runAt(location,()->{
            if(holograms.update(id(farmer),lines(farmer)))created.put(farmer.getId(),true);
            else if(created.getOrDefault(farmer.getId(),false))holograms.delete(id(farmer));
        });
    }

    public void remove(Farmer farmer){
        if(holograms==null||farmer==null)return;
        created.remove(farmer.getId());
        Location location=locationOf(farmer);
        if(location==null)return;
        scheduler.runAt(location,()->holograms.delete(id(farmer)));
    }

    public void refreshAll(Iterable<Farmer> farmers){
        if(holograms==null)return;
        for(Farmer farmer:farmers)create(farmer);
    }

    private Location locationOf(Farmer farmer){
        World world=Bukkit.getWorld(farmer.getWorldId());
        double height=hologramConfig==null?1.0:hologramConfig.heightFor(farmer.getEntityType());
        return world==null?null:new Location(world,farmer.getX(),farmer.getY()+height,farmer.getZ());
    }

    private String id(Farmer farmer){return "lbfarmer-"+farmer.getId();}

    private List<String> lines(Farmer farmer){
        String level=String.valueOf(farmer.getLevel().level());
        String region=farmer.getRegionId().isBlank()?"-":farmer.getRegionId();
        String fullness=String.format(java.util.Locale.US,"%.0f%%",farmer.fullnessPercent());
        String owner=name(farmer);
        String displayName=farmer.getName().isBlank()?owner:farmer.getName();
        com.lbfarmer.config.HologramConfig cfg=hologramConfig;
        if(cfg!=null&&cfg.enabled()&&!cfg.content().isEmpty()){
            List<String> out=new java.util.ArrayList<>();
            for(String raw:cfg.content())
                out.add(raw.replace("{level}",level).replace("{region}",region).replace("{fullness}",fullness)
                        .replace("{owner}",owner).replace("{name}",displayName)
                        .replace("{xp}",String.format(java.util.Locale.US,"%.0f",farmer.getStoredXp()))
                        .replace("{entity}",farmer.getEntityType()));
            return out;
        }
        return List.of(
            "&eLv. "+level+" &f"+displayName,
            "&7Region: &f"+region,
            "&7Storage: &f"+fullness
        );
    }

    private String name(Farmer farmer){
        String n=Bukkit.getOfflinePlayer(farmer.getOwnerId()).getName();
        return n==null?farmer.getOwnerId().toString().substring(0,8):n;
    }

    @Override public void close(){
        for(UUID id:created.keySet())created.remove(id);
    }
}