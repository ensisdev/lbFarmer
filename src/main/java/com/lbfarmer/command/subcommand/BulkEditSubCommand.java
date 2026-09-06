package com.lbfarmer.command.subcommand;

import com.lbfarmer.LbFarmerPlugin;
import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.util.MessageUtil;
import org.bukkit.command.CommandSender;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Bulk-edits a boolean setting across all farmers: /lbf bulkedit <setting> <true|false> */
public class BulkEditSubCommand implements SubCommand {
    @Override public String name() { return "bulkedit"; }
    @Override public boolean execute(CommandSender sender, String[] args) {
        if (!sender.hasPermission("lbfarmer.admin")) {
            sender.sendMessage(MessageUtil.prefixed("<red>You do not have permission.</red>", Map.of()));
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(MessageUtil.prefixed("<yellow>Usage: /lbf bulkedit <collecting|module:id> <true|false></yellow>", Map.of()));
            return true;
        }
        boolean value = Boolean.parseBoolean(args[1]);
        LbFarmerPlugin plugin = LbFarmerPlugin.getInstance();
        int changed = 0;
        String setting = args[0].toLowerCase(Locale.ROOT);
        for (Farmer f : new ArrayList<>(plugin.farmers().snapshot())) {
            if (setting.equals("collecting")) { f.setCollecting(value); changed++; }
            else if (setting.startsWith("module:")) {
                f.setModule(setting.substring(7), value);
                changed++;
            }
        }
        sender.sendMessage(MessageUtil.prefixed("<green>Updated " + changed + " farmers.</green>", Map.of()));
        return true;
    }
    @Override public List<String> tabComplete(CommandSender sender, String[] args) {
        if (args.length == 1) return List.of("collecting", "module:autosell", "module:autoharvest", "module:xpcollector");
        if (args.length == 2) return List.of("true", "false");
        return List.of();
    }
}
