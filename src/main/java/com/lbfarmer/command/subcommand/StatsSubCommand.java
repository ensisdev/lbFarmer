package com.lbfarmer.command.subcommand;

import com.lbfarmer.LbFarmerPlugin;
import com.lbfarmer.farmer.FarmerStats;
import com.lbfarmer.util.MessageUtil;
import org.bukkit.command.CommandSender;

import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Prints plugin-wide farmer aggregates. */
public class StatsSubCommand implements SubCommand {
    @Override public boolean execute(CommandSender sender,String[] args){
        if(!sender.hasPermission("lbfarmer.admin.stats")){sender.sendMessage(MessageUtil.prefixed(LbFarmerPlugin.getInstance().configs().lang().get("general.no-permission"),Map.of()));return true;}
        FarmerStats stats=new FarmerStats(LbFarmerPlugin.getInstance().farmers());
        sender.sendMessage(MessageUtil.component("<gold><bold>lbFarmer Statistics</bold></gold>",Map.of()));
        sender.sendMessage(MessageUtil.component("<gray>Farmers: <white>{count}</white></gray>",Map.of("count",stats.farmerCount())));
        sender.sendMessage(MessageUtil.component("<gray>Total stored items: <white>{stored}</white></gray>",Map.of("stored",stats.totalStoredItems())));
        sender.sendMessage(MessageUtil.component("<gray>Total earned: <white>{earned}</white></gray>",Map.of("earned",String.format(Locale.US,"%.2f",stats.totalEarned()))));
        return true;
    }
    @Override public List<String> tabComplete(CommandSender sender,String[] args){return Collections.emptyList();}
}
