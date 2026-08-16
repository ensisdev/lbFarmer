package com.lbfarmer.command.subcommand;

import com.lbfarmer.LbFarmerPlugin;
import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.util.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Opens the manage menu for the sender's first farmer or a named owner's farmer. */
public class ManageSubCommand implements SubCommand {
    @Override public boolean execute(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(MessageUtil.prefixed("<red>Only players can manage a farmer.</red>", Map.of()));
            return true;
        }
        if (!player.hasPermission("lbfarmer.use")) {
            player.sendMessage(MessageUtil.prefixed(LbFarmerPlugin.getInstance().configs().lang().get("general.no-permission"), Map.of()));
            return true;
        }
        var plugin = LbFarmerPlugin.getInstance();
        List<Farmer> farmers;
        if (args.length > 0) {
            UUID owner = resolve(args[0]);
            farmers = plugin.farmers().findByOwner(owner);
        } else {
            farmers = plugin.farmers().findByOwner(player.getUniqueId());
        }
        if (farmers.isEmpty()) {
            player.sendMessage(MessageUtil.prefixed("<red>No farmer found.</red>", Map.of()));
            return true;
        }
        plugin.gui().openManage(player, farmers.get(0), false);
        return true;
    }
    private UUID resolve(String input) {
        try {
            return UUID.fromString(input);
        } catch (IllegalArgumentException ignored) {
            return Bukkit.getOfflinePlayer(input).getUniqueId();
        }
    }
    @Override public List<String> tabComplete(CommandSender sender, String[] args) {
        if (args.length == 1) return Collections.emptyList();
        return Collections.emptyList();
    }
}