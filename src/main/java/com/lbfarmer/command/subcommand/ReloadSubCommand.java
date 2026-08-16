package com.lbfarmer.command.subcommand;

import com.lbfarmer.LbFarmerPlugin;
import com.lbfarmer.util.MessageUtil;
import org.bukkit.command.CommandSender;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Reloads configuration files (admin only). */
public class ReloadSubCommand implements SubCommand {
    @Override public boolean execute(CommandSender sender, String[] args) {
        if (!sender.hasPermission("lbfarmer.reload")) {
            sender.sendMessage(MessageUtil.prefixed(LbFarmerPlugin.getInstance().configs().lang().get("general.no-permission"), Map.of()));
            return true;
        }
        try {
            LbFarmerPlugin.getInstance().configs().reload();
            sender.sendMessage(MessageUtil.prefixed(LbFarmerPlugin.getInstance().configs().lang().get("general.reloaded"), Map.of()));
        } catch (IllegalStateException ex) {
            sender.sendMessage(MessageUtil.prefixed("<red>Reload failed: " + ex.getMessage() + "</red>", Map.of()));
        }
        return true;
    }
    @Override public List<String> tabComplete(CommandSender sender, String[] args) {
        return Collections.emptyList();
    }
}