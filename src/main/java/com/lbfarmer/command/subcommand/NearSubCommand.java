package com.lbfarmer.command.subcommand;

import com.lbfarmer.LbFarmerPlugin;
import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.util.MessageUtil;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Lists nearby farmers: /lbf near [radius] */
public class NearSubCommand implements SubCommand {
    @Override public String name() { return "near"; }
    @Override public boolean execute(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(MessageUtil.prefixed("<red>Only players.</red>", Map.of()));
            return true;
        }
        if (!sender.hasPermission("lbfarmer.admin")) {
            sender.sendMessage(MessageUtil.prefixed("<red>You do not have permission.</red>", Map.of()));
            return true;
        }
        int radius = 30;
        if (args.length > 0) try { radius = Math.max(1, Integer.parseInt(args[0])); } catch (NumberFormatException ignored) { }
        Location loc = player.getLocation();
        UUID world = loc.getWorld() == null ? null : loc.getWorld().getUID();
        double r2 = (double) radius * radius;
        int found = 0;
        for (Farmer f : LbFarmerPlugin.getInstance().farmers().snapshot()) {
            if (world != null && !world.equals(f.getWorldId())) continue;
            double dx = f.getX() - loc.getX(), dy = f.getY() - loc.getY(), dz = f.getZ() - loc.getZ();
            if (dx * dx + dy * dy + dz * dz > r2) continue;
            sender.sendMessage(MessageUtil.prefixed("<gray>- <white>" + f.getId().toString().substring(0, 8) + "</white> lvl " + f.getLevel().level() + " stored " + f.totalAmount() + "</gray>", Map.of()));
            found++;
        }
        sender.sendMessage(MessageUtil.prefixed("<green>Found " + found + " farmers within " + radius + " blocks.</green>", Map.of()));
        return true;
    }
    @Override public List<String> tabComplete(CommandSender sender, String[] args) { return List.of(); }
}
