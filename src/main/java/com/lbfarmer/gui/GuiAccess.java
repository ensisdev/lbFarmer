package com.lbfarmer.gui;

import com.lbfarmer.farmer.*;
import com.lbfarmer.hook.HookManager;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import java.util.Objects;

/** Central fail-closed membership and region authorization checks. */
public final class GuiAccess {
    private final FarmerManager farmers; private final HookManager hooks;
    public GuiAccess(FarmerManager farmers,HookManager hooks){this.farmers=Objects.requireNonNull(farmers);this.hooks=Objects.requireNonNull(hooks);}
    public Farmer current(Farmer farmer){return farmer==null?null:farmers.getFarmer(farmer.getId());}
    public boolean canOpen(Player player,Farmer farmer,FarmerRole required){Farmer current=current(farmer);FarmerRole role=current==null?null:current.roleOf(player.getUniqueId());return role!=null&&role.includes(required)&&regionAccess(player,current);}
    public boolean owner(Player player,Farmer farmer){Farmer current=current(farmer);return current!=null&&current.getOwnerId().equals(player.getUniqueId())&&regionAccess(player,current);}
    public boolean regionAccess(Player player,Farmer farmer){World world=Bukkit.getWorld(farmer.getWorldId());if(world==null)return false;Location location=new Location(world,farmer.getX(),farmer.getY(),farmer.getZ());return hooks.region().map(h->h.isAvailable()&&h.canAccess(player.getUniqueId(),location)).orElse(false);}
    public String regionAt(Player player){return hooks.region().filter(h->h.isAvailable()&&h.canAccess(player.getUniqueId(),player.getLocation())).flatMap(h->h.regionId(player.getLocation())).orElse(null);}
}
