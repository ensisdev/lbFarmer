package com.lbfarmer.farmer;

import com.lbfarmer.config.MainConfig;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachmentInfo;
import java.util.Objects;
import java.util.UUID;

/** Applies configured world/region and effective permission limits. */
public final class FarmerLimitService {
    private static final String PREFIX="lbfarmer.limit."; private final MainConfig config; private final FarmerManager farmers;
    public FarmerLimitService(MainConfig config,FarmerManager farmers){this.config=Objects.requireNonNull(config);this.farmers=Objects.requireNonNull(farmers);}
    public int getMaxFarmers(UUID id){int max=config.playerLimit();Player p=Bukkit.getPlayer(id);if(p!=null)for(PermissionAttachmentInfo info:p.getEffectivePermissions())if(info.getValue()&&info.getPermission().startsWith(PREFIX))try{max=Math.max(max,Integer.parseInt(info.getPermission().substring(PREFIX.length())));}catch(NumberFormatException ignored){}return max;}
    public boolean canCreate(UUID id){return farmers.findByOwner(id).size()<getMaxFarmers(id);}
    public boolean canCreate(UUID id,String world,String region){if(!config.isWorldEnabled(world)||!canCreate(id))return false;long count=farmers.findByOwner(id).stream().filter(f->f.getWorldName().equalsIgnoreCase(world)&&f.getRegionId().equalsIgnoreCase(region)).count();return count<config.regionLimit();}

}
