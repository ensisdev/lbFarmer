package com.lbfarmer.command.subcommand;

import com.lbfarmer.LbFarmerPlugin;
import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.farmer.FarmerRole;
import com.lbfarmer.farmer.SellService;
import com.lbfarmer.util.MessageUtil;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Sells farmer stock from the command line: nearest farmer or all farmers. */
public class SellSubCommand implements SubCommand {
    @Override
    public boolean execute(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(MessageUtil.prefixed("<red>Only players can sell farmer stock.</red>", Map.of()));
            return true;
        }
        LbFarmerPlugin plugin = LbFarmerPlugin.getInstance();
        if (!player.hasPermission("lbfarmer.sell")) {
            player.sendMessage(MessageUtil.prefixed(plugin.configs().lang().get("general.no-permission"), Map.of()));
            return true;
        }
        if (args.length > 0 && !args[0].equalsIgnoreCase("all")) {
            player.sendMessage(MessageUtil.prefixed(plugin.configs().lang().get("sell.usage"), Map.of()));
            return true;
        }
        if (args.length > 0) {
            sellAllFarmers(player, plugin);
        } else {
            sellNearest(player, plugin);
        }
        return true;
    }

    private void sellNearest(Player player, LbFarmerPlugin plugin) {
        double radius = plugin.configs().main().collectRadius();
        double radiusSq = radius * radius;
        Location loc = player.getLocation();
        UUID worldId = loc.getWorld() == null ? null : loc.getWorld().getUID();
        Farmer nearest = null;
        double best = Double.MAX_VALUE;
        for (Farmer farmer : plugin.farmers().snapshot()) {
            FarmerRole role = farmer.roleOf(player.getUniqueId());
            if (role == null || !role.includes(FarmerRole.MEMBER)) continue;
            if (worldId == null || !worldId.equals(farmer.getWorldId())) continue;
            double dx = farmer.getX() - loc.getX();
            double dy = farmer.getY() - loc.getY();
            double dz = farmer.getZ() - loc.getZ();
            double distSq = dx * dx + dy * dy + dz * dz;
            if (distSq <= radiusSq && distSq < best) {
                best = distSq;
                nearest = farmer;
            }
        }
        if (nearest == null) {
            player.sendMessage(MessageUtil.prefixed(plugin.configs().lang().get("sell.no-farmer-nearby"), Map.of()));
            return;
        }
        sellOne(player, plugin, nearest);
    }

    private void sellOne(Player player, LbFarmerPlugin plugin, Farmer farmer) {
        Optional<SellService.Sale> sale = plugin.sellService().sellAll(player, farmer);
        if (sale.isPresent()) {
            SellService.Sale s = sale.get();
            player.sendMessage(MessageUtil.prefixed(plugin.configs().lang().get("sell.success"),
                    Map.of("amount", s.amount(), "money", String.format(Locale.US, "%.2f", s.net()))));
            return;
        }
        String key = farmer.totalAmount() == 0 ? "sell.nothing-to-sell" : "sell.failed";
        player.sendMessage(MessageUtil.prefixed(plugin.configs().lang().get(key), Map.of()));
    }

    private void sellAllFarmers(Player player, LbFarmerPlugin plugin) {
        int farmersSold = 0;
        long totalItems = 0;
        double totalNet = 0;
        for (Farmer farmer : plugin.farmers().snapshot()) {
            FarmerRole role = farmer.roleOf(player.getUniqueId());
            if (role == null || !role.includes(FarmerRole.MEMBER)) continue;
            if (farmer.totalAmount() == 0) continue;
            Optional<SellService.Sale> sale = plugin.sellService().sellAll(player, farmer);
            if (sale.isPresent()) {
                farmersSold++;
                totalItems += sale.get().amount();
                totalNet += sale.get().net();
            }
        }
        if (farmersSold == 0) {
            player.sendMessage(MessageUtil.prefixed(plugin.configs().lang().get("sell.nothing-to-sell"), Map.of()));
            return;
        }
        player.sendMessage(MessageUtil.prefixed(plugin.configs().lang().get("sell.all-success"),
                Map.of("farmers", farmersSold, "amount", totalItems, "money", String.format(Locale.US, "%.2f", totalNet))));
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        if (args.length == 1 && sender.hasPermission("lbfarmer.sell")) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            if ("all".startsWith(prefix)) return List.of("all");
        }
        return List.of();
    }
}
