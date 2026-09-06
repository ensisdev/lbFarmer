package com.lbfarmer.command.subcommand;

import com.lbfarmer.LbFarmerPlugin;
import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.util.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;

/** Deletes all farmers (console-safe): /lbf deleteall */
public class DeleteAllSubCommand implements SubCommand {
    @Override public String name() { return "deleteall"; }
    @Override public boolean execute(CommandSender sender, String[] args) {
        if (!sender.hasPermission("lbfarmer.admin.remove")) {
            sender.sendMessage(MessageUtil.prefixed("<red>You do not have permission.</red>", Map.of()));
            return true;
        }
        LbFarmerPlugin plugin = LbFarmerPlugin.getInstance();
        int count = 0;
        for (Farmer f : new java.util.ArrayList<>(plugin.farmers().snapshot())) {
            plugin.farmers().remove(f.getId());
            plugin.markers().remove(f);
            count++;
        }
        sender.sendMessage(MessageUtil.prefixed("<green>Deleted " + count + " farmers.</green>", Map.of()));
        return true;
    }
    @Override public List<String> tabComplete(CommandSender sender, String[] args) { return List.of(); }
}
