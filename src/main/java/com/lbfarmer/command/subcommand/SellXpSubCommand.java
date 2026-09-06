package com.lbfarmer.command.subcommand;

import com.lbfarmer.LbFarmerPlugin;
import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.util.CooldownService;
import com.lbfarmer.util.MessageUtil;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Sells stored XP: /lbf sellxp */
public class SellXpSubCommand implements SubCommand {
    @Override public String name() { return "sellxp"; }
    @Override public boolean execute(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(MessageUtil.prefixed("<red>Only players can sell XP.</red>", Map.of()));
            return true;
        }
        LbFarmerPlugin plugin = LbFarmerPlugin.getInstance();
        if (!player.hasPermission("lbfarmer.sell")) {
            player.sendMessage(MessageUtil.prefixed(plugin.configs().lang().get("general.no-permission"), Map.of()));
            return true;
        }
        CooldownService cd = plugin.cooldowns();
        if (cd != null && !cd.tryUse(player.getUniqueId(), "sell-xp")) {
            player.sendMessage(MessageUtil.prefixed("<red>Please wait " + cd.remaining(player.getUniqueId(), "sell-xp") + "s.</red>", Map.of()));
            return true;
        }
        var owned = plugin.farmers().findByOwner(player.getUniqueId());
        if (owned.isEmpty()) {
            player.sendMessage(MessageUtil.prefixed(plugin.configs().lang().get("sell.nothing-to-sell"), Map.of()));
            return true;
        }
        Farmer farmer = owned.get(0);
        var sale = plugin.sellService().sellXp(player, farmer);
        if (sale.isPresent())
            player.sendMessage(MessageUtil.prefixed("<green>Sold XP for <white>" + String.format(Locale.US, "%.2f", sale.get().net()) + "</white> net.</green>", Map.of()));
        else
            player.sendMessage(MessageUtil.prefixed(plugin.configs().lang().get("sell.nothing-to-sell"), Map.of()));
        return true;
    }
    @Override public List<String> tabComplete(CommandSender sender, String[] args) { return List.of(); }
}
