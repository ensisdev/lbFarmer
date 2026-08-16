package com.lbfarmer.listener;

import com.lbfarmer.gui.framework.ClickGuard;
import com.lbfarmer.gui.framework.GuiHolder;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.PlayerQuitEvent;
import java.util.Objects;

/** Exploit-safe router for all custom inventory sessions. */
public final class GuiClickListener implements Listener {
    private final ClickGuard guard;
    public GuiClickListener(ClickGuard guard){this.guard=Objects.requireNonNull(guard);}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=false) public void click(InventoryClickEvent event){if(!(event.getView().getTopInventory().getHolder() instanceof GuiHolder holder))return;event.setCancelled(true);if(!(event.getWhoClicked() instanceof Player player)||holder.viewerId()!=null&&!holder.viewerId().equals(player.getUniqueId()))return;if(event.getClickedInventory()!=event.getView().getTopInventory()||guard.isUnsafe(event))return;if(!guard.allow(player.getUniqueId(),"gui-click"))return;try{holder.onClick(event);}catch(RuntimeException ex){player.closeInventory();}}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=false) public void drag(InventoryDragEvent event){if(event.getView().getTopInventory().getHolder() instanceof GuiHolder)event.setCancelled(true);}
    @EventHandler(priority=EventPriority.MONITOR) public void close(InventoryCloseEvent event){if(event.getInventory().getHolder() instanceof GuiHolder holder){holder.onClose();guard.cleanupCooldowns(event.getPlayer().getUniqueId());}}
    @EventHandler public void quit(PlayerQuitEvent event){guard.cleanup(event.getPlayer().getUniqueId());}
}
