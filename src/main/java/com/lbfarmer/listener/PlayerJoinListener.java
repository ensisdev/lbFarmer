package com.lbfarmer.listener;

import com.lbfarmer.gui.framework.ClickGuard;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import java.util.Objects;

/** Clears per-player GUI state on quit so no stale locks or cooldowns leak. */
public final class PlayerJoinListener implements Listener {
    private final ClickGuard guard;
    public PlayerJoinListener(ClickGuard guard){this.guard=Objects.requireNonNull(guard);}
    @EventHandler public void quit(PlayerQuitEvent event){guard.cleanup(event.getPlayer().getUniqueId());}
}
