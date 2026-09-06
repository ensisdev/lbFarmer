package com.lbfarmer.listener;

import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.farmer.FarmerRole;
import com.lbfarmer.gui.GuiManager;
import com.lbfarmer.npc.NpcService;
import com.lbfarmer.util.MessageUtil;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;

import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

/** Opens the farmer menu when a farmer NPC entity is right-clicked. */
public final class NpcClickListener implements Listener {
    private final Supplier<NpcService> npcs;
    private final GuiManager gui;

    public NpcClickListener(Supplier<NpcService> npcs, GuiManager gui) {
        this.npcs = Objects.requireNonNull(npcs);
        this.gui = Objects.requireNonNull(gui);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    public void onInteract(PlayerInteractEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (!(event.getRightClicked() instanceof org.bukkit.entity.Entity entity)) return;
        NpcService service = npcs.get();
        if (service == null || !service.available()) return;
        Farmer farmer = service.farmerOf(entity).orElse(null);
        if (farmer == null) return;
        event.setCancelled(true);
        Player player = event.getPlayer();
        if (player.hasPermission("lbfarmer.bypass")
                || gui.access().canOpen(player, farmer, FarmerRole.MEMBER)) {
            gui.openMain(player, farmer);
        } else {
            player.sendMessage(MessageUtil.prefixed("<red>You can no longer access this farmer.</red>", Map.of()));
        }
    }
}
