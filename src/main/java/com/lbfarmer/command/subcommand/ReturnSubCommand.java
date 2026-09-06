package com.lbfarmer.command.subcommand;

import com.lbfarmer.LbFarmerPlugin;
import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.farmer.FarmerLog;
import com.lbfarmer.util.CooldownService;
import com.lbfarmer.util.MessageUtil;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;

/** Returns a farmer for a partial refund (uxmFarmer returnfarmer, default 75%). */
public class ReturnSubCommand implements SubCommand {
    @Override public String name() { return "return"; }
    @Override public boolean execute(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(MessageUtil.prefixed("<red>Only players can return farmers.</red>", Map.of()));
            return true;
        }
        LbFarmerPlugin plugin = LbFarmerPlugin.getInstance();
        var owned = plugin.farmers().findByOwner(player.getUniqueId());
        if (owned.isEmpty()) {
            player.sendMessage(MessageUtil.prefixed("<red>You do not own a farmer.</red>", Map.of()));
            return true;
        }
        CooldownService cd = plugin.cooldowns();
        if (cd != null && !cd.tryUse(player.getUniqueId(), "return")) {
            player.sendMessage(MessageUtil.prefixed("<red>Please wait " + cd.remaining(player.getUniqueId(), "return") + "s before returning again.</red>", Map.of()));
            return true;
        }
        Farmer farmer = owned.get(0);
        double refund = plugin.configs().main().purchasePrice() * plugin.configs().main().returnPercent() / 100.0;
        plugin.farmers().remove(farmer.getId());
        plugin.markers().remove(farmer);
        if (refund > 0) plugin.hooks().economy().deposit(player.getUniqueId(), refund);
        farmer.addLog(FarmerLog.now(player.getUniqueId(), FarmerLog.LogType.RETURN, "refunded " + refund));
        player.sendMessage(MessageUtil.prefixed("<green>Farmer returned for <white>" + String.format(java.util.Locale.US, "%.2f", refund) + "</white>.</green>", Map.of()));
        return true;
    }
    @Override public List<String> tabComplete(CommandSender sender, String[] args) { return List.of(); }
}
