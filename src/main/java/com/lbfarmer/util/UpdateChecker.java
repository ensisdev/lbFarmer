package com.lbfarmer.util;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;

/** Notifies admins on join when a newer version is known (version string injected at build). */
public final class UpdateChecker implements Listener {
    public static final String CURRENT_VERSION = "1.0.0";

    private final JavaPlugin plugin;
    private volatile String latest;

    public UpdateChecker(JavaPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin);
    }

    /** Sets the known latest version (e.g. from a release feed); null clears. */
    public void setLatest(String version) {
        this.latest = version;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        String known = latest;
        if (known == null || known.equalsIgnoreCase(CURRENT_VERSION)) return;
        Player player = event.getPlayer();
        if (!player.hasPermission("lbfarmer.admin")) return;
        Bukkit.getScheduler().runTaskLater(plugin, () ->
                player.sendMessage(MessageUtil.prefixed(
                        "<yellow>lbFarmer update available: <white>" + known + "</white> (running " + CURRENT_VERSION + ").</yellow>",
                        java.util.Map.of())), 40L);
    }
}
