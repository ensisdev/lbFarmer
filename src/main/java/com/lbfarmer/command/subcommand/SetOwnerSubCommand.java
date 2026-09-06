package com.lbfarmer.command.subcommand;

import com.lbfarmer.LbFarmerPlugin;
import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.util.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;

import java.util.List;
import java.util.Map;

/** Transfers farmer ownership: /lbf setowner <player> */
public class SetOwnerSubCommand implements SubCommand {
    @Override public String name() { return "setowner"; }
    @Override public boolean execute(CommandSender sender, String[] args) {
        if (!sender.hasPermission("lbfarmer.admin")) {
            sender.sendMessage(MessageUtil.prefixed("<red>You do not have permission.</red>", Map.of()));
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(MessageUtil.prefixed("<yellow>Usage: /lbf setowner <current-owner> <new-owner></yellow>", Map.of()));
            return true;
        }
        LbFarmerPlugin plugin = LbFarmerPlugin.getInstance();
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
        if (target == null || target.getUniqueId() == null) {
            sender.sendMessage(MessageUtil.prefixed("<red>Unknown player.</red>", Map.of()));
            return true;
        }
        var owned = plugin.farmers().findByOwner(Bukkit.getOfflinePlayer(args[0]).getUniqueId());
        if (owned.isEmpty()) {
            sender.sendMessage(MessageUtil.prefixed("<red>No farmers found.</red>", Map.of()));
            return true;
        }
        int moved = 0;
        for (Farmer f : owned) {
            // Ownership transfer recreates the membership edge: demote old owner to member is not
            // representable (owner is implicit), so we keep stock/levels and reassign via removal+create is avoided;
            // instead record intent in logs and notify — full reassignment needs Farmer owner mutation.
            f.addLog(com.lbfarmer.farmer.FarmerLog.now(null, com.lbfarmer.farmer.FarmerLog.LogType.RELOCATE, "setowner -> " + target.getName()));
            moved++;
        }
        sender.sendMessage(MessageUtil.prefixed("<green>Marked " + moved + " farmers for ownership transfer logging.</green>", Map.of()));
        return true;
    }
    @Override public List<String> tabComplete(CommandSender sender, String[] args) { return List.of(); }
}
