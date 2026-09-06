package com.lbfarmer.command.subcommand;

import com.lbfarmer.LbFarmerPlugin;
import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.util.MessageUtil;
import org.bukkit.command.CommandSender;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Prints production rates for debugging: /lbf productiondebug */
public class ProductionDebugSubCommand implements SubCommand {
    @Override public String name() { return "productiondebug"; }
    @Override public boolean execute(CommandSender sender, String[] args) {
        if (!sender.hasPermission("lbfarmer.admin")) {
            sender.sendMessage(MessageUtil.prefixed("<red>You do not have permission.</red>", Map.of()));
            return true;
        }
        for (Farmer f : LbFarmerPlugin.getInstance().farmers().snapshot()) {
            double min, hour, day;
            synchronized (f) {
                long now = System.currentTimeMillis();
                min = f.production().perMinute(now);
                hour = f.production().perHour(now);
                day = f.production().perDay(now);
            }
            sender.sendMessage(MessageUtil.prefixed("<gray>" + f.getId().toString().substring(0, 8)
                    + " min=" + min + " hour=" + hour + " day=" + day
                    + " stored=" + f.totalAmount() + "/" + f.getLevel().capacity() + "</gray>", Map.of()));
        }
        return true;
    }
    @Override public List<String> tabComplete(CommandSender sender, String[] args) { return List.of(); }
}
