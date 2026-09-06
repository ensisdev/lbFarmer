package com.lbfarmer.listener;

import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.farmer.FarmerManager;
import com.lbfarmer.marker.MarkerService;
import com.lbfarmer.notify.NotificationService;
import com.lbfarmer.scheduler.SchedulerAdapter;
import com.lbfarmer.util.MessageUtil;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/** Captures one pending chat rename prompt per player and applies sanitized input on the player's thread. */
public final class RenamePromptListener implements Listener {
    private static final Pattern TAG=Pattern.compile("<[^>]*>"); private static final int MAX_LENGTH=32;
    private final SchedulerAdapter scheduler; private final NotificationService notifications; private final FarmerManager farmers; private final MarkerService markers;
    private final Map<UUID,Pending> pending=Collections.synchronizedMap(new HashMap<>());
    public RenamePromptListener(SchedulerAdapter scheduler,NotificationService notifications,FarmerManager farmers,MarkerService markers){this.scheduler=Objects.requireNonNull(scheduler);this.notifications=Objects.requireNonNull(notifications);this.farmers=Objects.requireNonNull(farmers);this.markers=Objects.requireNonNull(markers);}

    /** Opens a one-shot chat prompt for the player, replacing any previous pending prompt. */
    public void prompt(Player player,UUID farmerId,long timeoutSeconds){Objects.requireNonNull(player);Objects.requireNonNull(farmerId);Pending entry=new Pending(farmerId);pending.put(player.getUniqueId(),entry);notifications.message(player,"<aqua>Enter a new farmer name in chat, or type <white>cancel</white> to abort.");scheduler.runLater(()->{if(pending.get(player.getUniqueId())==entry){pending.remove(player.getUniqueId());notifications.notify(player.getUniqueId(),"<red>Rename prompt expired. No changes were made.");}},Math.max(1L,timeoutSeconds*20L));}

    @SuppressWarnings("deprecation")
    @EventHandler(priority=EventPriority.LOWEST)
    public void onChat(AsyncPlayerChatEvent event){Pending entry=pending.remove(event.getPlayer().getUniqueId());if(entry==null)return;event.setCancelled(true);Player player=event.getPlayer();String input=event.getMessage();scheduler.runFor(player,()->handle(player,entry.farmerId,input));}

    private void handle(Player player,UUID farmerId,String raw){Farmer farmer=farmers.getFarmer(farmerId);if(farmer==null){notifications.message(player,"<red>Farmer not found. Rename aborted.");return;}String clean=sanitize(raw);if(clean.equalsIgnoreCase("cancel")){notifications.message(player,"<yellow>Rename cancelled.");return;}if(clean.isEmpty()){notifications.message(player,"<red>Invalid name. Rename cancelled.");return;}farmer.setName(clean);markers.update(farmer);notifications.chat(player,MessageUtil.prefixed("<green>Farmer renamed to <white>{name}</white>.",Map.of("name",clean)));}

    private String sanitize(String raw){String value=TAG.matcher(raw==null?"":raw).replaceAll("").trim();return value.length()>MAX_LENGTH?value.substring(0,MAX_LENGTH):value;}
    private record Pending(UUID farmerId){}
}
