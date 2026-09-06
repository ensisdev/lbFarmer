package com.lbfarmer.command;

import com.lbfarmer.LbFarmerPlugin;
import com.lbfarmer.farmer.Farmer;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/** Supplies context-aware completion for /lbfarmer. */
public class LbFarmerTabCompleter implements TabCompleter {
    private final FarmerCommand command;

    public LbFarmerTabCompleter(FarmerCommand command) {
        this.command = command;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            return this.command.names().stream()
                    .filter(name -> name.startsWith(prefix) && visible(sender, name))
                    .toList();
        }
        if (args.length == 2) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            if (sub.equals("give") && sender.hasPermission("lbfarmer.admin.give")) {
                return matching(Bukkit.getOnlinePlayers().stream().map(p -> p.getName()).toList(), args[1]);
            }
            if (sub.equals("voucher") && sender.hasPermission("lbfarmer.admin.voucher")) {
                return matching(Bukkit.getOnlinePlayers().stream().map(p -> p.getName()).toList(), args[1]);
            }
            if (sub.equals("egg") && sender.hasPermission("lbfarmer.admin.egg")) {
                return matching(Bukkit.getOnlinePlayers().stream().map(p -> p.getName()).toList(), args[1]);
            }
            if (sub.equals("remove") && sender.hasPermission("lbfarmer.admin.remove")) {
                return matching(ownerNames(), args[1]);
            }
            if (sub.equals("invite") && sender.hasPermission("lbfarmer.role.invite")) {
                return matching(allPlayerNames(), args[1]);
            }
            if (sub.equals("sell") && sender.hasPermission("lbfarmer.sell")) {
                return matching(List.of("all"), args[1]);
            }
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("invite") && sender.hasPermission("lbfarmer.role.invite")) {
            return matching(List.of("coop", "member"), args[2]);
        }
        if (args.length == 3 && (args[0].equalsIgnoreCase("voucher") || args[0].equalsIgnoreCase("egg"))
                && sender.hasPermission(args[0].equalsIgnoreCase("voucher") ? "lbfarmer.admin.voucher" : "lbfarmer.admin.egg")) {
            return matching(List.of("1", "16", "32", "64"), args[2]);
        }
        if (args.length == 4 && (args[0].equalsIgnoreCase("voucher") || args[0].equalsIgnoreCase("egg"))
                && sender.hasPermission(args[0].equalsIgnoreCase("voucher") ? "lbfarmer.admin.voucher" : "lbfarmer.admin.egg")) {
            return matching(levelNames(), args[3]);
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("remove") && sender.hasPermission("lbfarmer.admin.remove")) {
            UUID owner = resolveOwner(args[1]);
            if (owner == null) return List.of();
            return matching(LbFarmerPlugin.getInstance().farmers().findByOwner(owner).stream()
                    .map(f -> f.getId().toString()).toList(), args[2]);
        }
        return List.of();
    }

    private boolean visible(CommandSender sender, String name) {
        if (name.equals("interact")) return false;
        return switch (name) {
            case "admin" -> sender.hasPermission("lbfarmer.admin.gui");
            case "give" -> sender.hasPermission("lbfarmer.admin.give");
            case "voucher" -> sender.hasPermission("lbfarmer.admin.voucher");
            case "egg" -> sender.hasPermission("lbfarmer.admin.egg");
            case "remove" -> sender.hasPermission("lbfarmer.admin.remove");
            case "stats" -> sender.hasPermission("lbfarmer.admin.stats");
            case "invite" -> sender.hasPermission("lbfarmer.role.invite");
            case "sell" -> sender.hasPermission("lbfarmer.sell");
            default -> true;
        };
    }

    private List<String> levelNames() {
        return LbFarmerPlugin.getInstance().configs().levels().all().keySet().stream()
                .map(String::valueOf).toList();
    }

    private List<String> allPlayerNames() {
        Set<String> names = new LinkedHashSet<>();
        Bukkit.getOnlinePlayers().forEach(p -> names.add(p.getName()));
        for (org.bukkit.OfflinePlayer offline : Bukkit.getOfflinePlayers()) {
            String name = offline.getName();
            if (name != null && !name.isBlank()) names.add(name);
        }
        return new ArrayList<>(names);
    }

    private List<String> ownerNames() {
        Set<String> names = new LinkedHashSet<>();
        for (Farmer farmer : LbFarmerPlugin.getInstance().farmers().snapshot()) {
            String name = Bukkit.getOfflinePlayer(farmer.getOwnerId()).getName();
            if (name != null && !name.isBlank()) names.add(name);
        }
        return new ArrayList<>(names);
    }

    private UUID resolveOwner(String name) {
        for (Farmer farmer : LbFarmerPlugin.getInstance().farmers().snapshot()) {
            String owner = Bukkit.getOfflinePlayer(farmer.getOwnerId()).getName();
            if (name.equalsIgnoreCase(owner)) return farmer.getOwnerId();
        }
        return null;
    }

    private List<String> matching(List<String> values, String prefix) {
        String lower = prefix.toLowerCase(Locale.ROOT);
        return values.stream().filter(v -> v.toLowerCase(Locale.ROOT).startsWith(lower)).toList();
    }
}
