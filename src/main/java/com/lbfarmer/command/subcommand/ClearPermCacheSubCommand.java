package com.lbfarmer.command.subcommand;

import com.lbfarmer.LbFarmerPlugin;
import com.lbfarmer.util.MessageUtil;
import org.bukkit.command.CommandSender;

import java.util.List;
import java.util.Map;

/** Clears the permission cache: /lbf clearpermcache */
public class ClearPermCacheSubCommand implements SubCommand {
    @Override public String name() { return "clearpermcache"; }
    @Override public boolean execute(CommandSender sender, String[] args) {
        if (!sender.hasPermission("lbfarmer.admin")) {
            sender.sendMessage(MessageUtil.prefixed("<red>You do not have permission.</red>", Map.of()));
            return true;
        }
        LbFarmerPlugin.getInstance().hooks().permissions().invalidateAll();
        sender.sendMessage(MessageUtil.prefixed("<green>Permission cache cleared.</green>", Map.of()));
        return true;
    }
    @Override public List<String> tabComplete(CommandSender sender, String[] args) { return List.of(); }
}
