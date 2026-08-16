package com.lbfarmer.command.subcommand;

import com.lbfarmer.LbFarmerPlugin;
import com.lbfarmer.util.MessageUtil;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Opens or executes the farmer purchase workflow. */
public class BuySubCommand implements SubCommand {
    @Override public boolean execute(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(MessageUtil.prefixed("<red>Only players can buy a farmer.</red>", Map.of()));
            return true;
        }
        if (!player.hasPermission("lbfarmer.use")) {
            player.sendMessage(MessageUtil.prefixed(LbFarmerPlugin.getInstance().configs().lang().get("general.no-permission"), Map.of()));
            return true;
        }
        var gui = LbFarmerPlugin.getInstance().gui();
        if (gui != null) gui.openBuy(player);
        return true;
    }
    @Override public List<String> tabComplete(CommandSender sender, String[] args) {
        return Collections.emptyList();
    }
}