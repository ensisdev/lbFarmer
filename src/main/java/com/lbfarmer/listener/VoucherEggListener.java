package com.lbfarmer.listener;

import com.lbfarmer.LbFarmerPlugin;
import com.lbfarmer.config.MainConfig;
import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.farmer.FarmerLevel;
import com.lbfarmer.util.MessageUtil;
import com.lbfarmer.voucher.FarmerItems;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Egg;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerEggThrowEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.metadata.MetadataValue;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Redeems farmer vouchers on right-click and hatches farmer eggs where they land. */
public final class VoucherEggListener implements Listener {
    private static final String EGG_META="lbfarmer:farmer-egg-level";
    private final LbFarmerPlugin plugin;
    public VoucherEggListener(LbFarmerPlugin plugin){this.plugin=plugin;}

    @EventHandler
    public void onVoucherUse(PlayerInteractEvent event){
        if(event.getHand()!=EquipmentSlot.HAND)return;
        Action action=event.getAction();
        if(action!=Action.RIGHT_CLICK_AIR&&action!=Action.RIGHT_CLICK_BLOCK)return;
        Player player=event.getPlayer();
        ItemStack item=player.getInventory().getItemInMainHand();
        Integer tagged=FarmerItems.voucherLevel(item);
        if(tagged==null)return;
        event.setCancelled(true);
        MainConfig main=plugin.configs().main();
        if(!main.voucherEnabled())return;
        World world=player.getWorld();
        Location loc=player.getLocation();
        UUID uuid=player.getUniqueId();
        if(!main.isWorldEnabled(world.getName())){tell(player,"voucher.world-disabled");return;}
        String region=plugin.hooks().region().filter(h->h.isAvailable()&&h.canBuild(uuid,loc)).flatMap(h->h.regionId(loc)).orElse(null);
        if(region==null){tell(player,"voucher.no-region");return;}
        if(!plugin.limits().canCreate(uuid,world.getName(),region)){tell(player,"gui.limit-reached");return;}
        consumeOne(player);
        Farmer farmer=create(uuid,world,region,loc,tagged);
        if(farmer==null){
            giveOrDrop(player,FarmerItems.voucher(plugin,tagged));
            tell(player,"voucher.create-failed");
            return;
        }
        plugin.markers().create(farmer);
        if(plugin.npcs()!=null)plugin.npcs().create(farmer);
        tell(player,"voucher.success",Map.of("farmer",farmer.getName(),"level",String.valueOf(farmer.getLevel().level())));
    }

    @EventHandler
    public void onEggThrow(PlayerEggThrowEvent event){
        if(!plugin.configs().main().eggEnabled())return;
        Egg egg=event.getEgg();
        if(!(egg.getShooter() instanceof Player player))return;
        Integer tagged=FarmerItems.eggLevel(egg.getItem());
        if(tagged==null)tagged=FarmerItems.eggLevel(player.getInventory().getItemInMainHand());
        if(tagged==null)return;
        egg.setMetadata(EGG_META,new FixedMetadataValue(plugin,tagged));
    }

    @EventHandler
    public void onEggLand(ProjectileHitEvent event){
        if(!(event.getEntity() instanceof Egg egg))return;
        List<MetadataValue> meta=egg.getMetadata(EGG_META);
        if(meta.isEmpty())return;
        if(!(egg.getShooter() instanceof Player player))return;
        int tagged=meta.get(0).asInt();
        MainConfig main=plugin.configs().main();
        Location loc=hitLocation(event,egg);
        World world=loc.getWorld();
        UUID uuid=player.getUniqueId();
        if(world==null||!main.isWorldEnabled(world.getName())){tell(player,"egg.world-disabled");return;}
        String region=plugin.hooks().region().filter(h->h.isAvailable()&&h.canBuild(uuid,loc)).flatMap(h->h.regionId(loc)).orElse(null);
        if(region==null){tell(player,"egg.no-region");return;}
        if(!plugin.limits().canCreate(uuid,world.getName(),region)){tell(player,"gui.limit-reached");return;}
        Farmer farmer=create(uuid,world,region,loc,tagged);
        if(farmer==null){tell(player,"egg.create-failed");return;}
        plugin.markers().create(farmer);
        if(plugin.npcs()!=null)plugin.npcs().create(farmer);
        tell(player,"egg.success",Map.of("farmer",farmer.getName(),"level",String.valueOf(farmer.getLevel().level())));
    }

    private Farmer create(UUID owner,World world,String region,Location loc,int level){
        FarmerLevel farmerLevel=plugin.configs().levels().all().get(FarmerItems.clampLevel(plugin,level));
        if(farmerLevel==null)farmerLevel=plugin.configs().levels().all().get(1);
        if(farmerLevel==null)return null;
        return plugin.farmers().createFarmer(owner,world.getUID(),world.getName(),region,loc.getX(),loc.getY(),loc.getZ(),farmerLevel);
    }

    private void tell(Player player,String key){player.sendMessage(MessageUtil.prefixed(plugin.configs().lang().get(key),Map.of()));}

    private void tell(Player player,String key,Map<String,?> placeholders){player.sendMessage(MessageUtil.prefixed(plugin.configs().lang().get(key),placeholders));}

    private static Location hitLocation(ProjectileHitEvent event,Egg egg){
        Block block=event.getHitBlock();
        if(block!=null)return block.getLocation().add(0.5,1.0,0.5);
        return egg.getLocation();
    }

    private static void consumeOne(Player player){
        ItemStack hand=player.getInventory().getItemInMainHand();
        if(hand.getAmount()<=1)player.getInventory().setItemInMainHand(null);
        else hand.setAmount(hand.getAmount()-1);
    }

    private static void giveOrDrop(Player player,ItemStack item){
        for(ItemStack leftover:player.getInventory().addItem(item).values())player.getWorld().dropItemNaturally(player.getLocation(),leftover);
    }
}
