package com.lbfarmer.listener;

import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.farmer.FarmerManager;
import com.lbfarmer.util.MessageUtil;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;

import java.util.Map;
import java.util.Objects;

/**
 * Protects the marker block at a farmer's position from being broken, so a
 * farmer cannot be removed by griefing. Management goes through
 * {@code /lbfarmer manage}.
 */
public final class BlockBreakListener implements Listener {
    private final FarmerManager farmers;

    public BlockBreakListener(FarmerManager farmers){this.farmers=Objects.requireNonNull(farmers);}

    @EventHandler(ignoreCancelled=true)
    public void onBreak(BlockBreakEvent event){
        int x=event.getBlock().getX(),y=event.getBlock().getY(),z=event.getBlock().getZ();
        for(Farmer farmer:farmers.snapshot()){
            if(!farmer.getWorldId().equals(event.getBlock().getWorld().getUID()))continue;
            if(farmer.getX()!=x||farmer.getY()!=y||farmer.getZ()!=z)continue;
            event.setCancelled(true);
            event.getPlayer().sendMessage(MessageUtil.prefixed("<red>This farmer marker is protected. Use <white>/lbfarmer manage</white> to manage it.</red>",Map.of()));
            return;
        }
    }
}