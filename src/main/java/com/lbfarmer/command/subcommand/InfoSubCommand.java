package com.lbfarmer.command.subcommand;

import com.lbfarmer.LbFarmerPlugin;
import com.lbfarmer.util.MessageUtil;
import org.bukkit.command.CommandSender;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Shows plugin and runtime statistics. */
public class InfoSubCommand implements SubCommand {
    @Override public boolean execute(CommandSender sender, String[] args) {
        if (!sender.hasPermission("lbfarmer.use")) {
            sender.sendMessage(MessageUtil.prefixed(LbFarmerPlugin.getInstance().configs().lang().get("general.no-permission"), Map.of()));
            return true;
        }
        var plugin = LbFarmerPlugin.getInstance();
        int count = plugin.farmers().snapshot().size();
        sender.sendMessage(MessageUtil.prefixed("<yellow>lbFarmer <white>v" + plugin.getDescription().getVersion() + "</white></yellow>", Map.of()));
        sender.sendMessage(MessageUtil.prefixed("<gray>Farmers loaded: <white>" + count + "</white></gray>", Map.of()));
        var hooks = plugin.hooks();
        if (hooks != null) {
            hooks.region().ifPresentOrElse(
                r -> sender.sendMessage(MessageUtil.prefixed("<gray>Region provider: <white>" + r.providerName() + "</white></gray>", Map.of())),
                () -> sender.sendMessage(MessageUtil.prefixed("<gray>Region provider: <white>none</white> (unrestricted)</gray>", Map.of())));
        }
        return true;
    }
    @Override public List<String> tabComplete(CommandSender sender, String[] args) {
        return Collections.emptyList();
    }
}