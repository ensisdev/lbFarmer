package com.lbfarmer.command.subcommand;

import com.lbfarmer.LbFarmerPlugin;
import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.farmer.FarmerRole;
import com.lbfarmer.util.MessageUtil;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Hidden subcommand executed by NPC click actions (e.g. ZNPCsPlus command
 * actions): opens the farmer menu after the usual access check.
 */
public class InteractSubCommand implements SubCommand {
    @Override public String name() { return "interact"; }

    @Override public boolean execute(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) return true;
        if (args.length < 1) return true;
        UUID id;
        try {
            id = UUID.fromString(args[0]);
        } catch (IllegalArgumentException e) {
            return true;
        }
        LbFarmerPlugin plugin = LbFarmerPlugin.getInstance();
        Farmer farmer = plugin.farmers().getFarmer(id);
        if (farmer == null) return true;
        if (player.hasPermission("lbfarmer.bypass")
                || plugin.gui().access().canOpen(player, farmer, FarmerRole.MEMBER)) {
            plugin.gui().openMain(player, farmer);
        } else {
            player.sendMessage(MessageUtil.prefixed("<red>You can no longer access this farmer.</red>", Map.of()));
        }
        return true;
    }

    @Override public List<String> tabComplete(CommandSender sender, String[] args) { return List.of(); }
}
