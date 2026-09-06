package com.lbfarmer.command.subcommand;

import com.lbfarmer.LbFarmerPlugin;
import com.lbfarmer.util.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Grants a free farmer at an online player's position. */
public class GiveSubCommand implements SubCommand {
    @Override public boolean execute(CommandSender sender,String[] args){
        if(!sender.hasPermission("lbfarmer.admin.give")){sender.sendMessage(MessageUtil.prefixed(LbFarmerPlugin.getInstance().configs().lang().get("general.no-permission"),Map.of()));return true;}
        if(args.length<1){sender.sendMessage(MessageUtil.prefixed("<yellow>Usage: /lbf give <player></yellow>",Map.of()));return true;}
        Player target=Bukkit.getPlayerExact(args[0]);
        if(target==null){sender.sendMessage(MessageUtil.prefixed("<red>Player <white>{player}</white> is not online.</red>",Map.of("player",args[0])));return true;}
        LbFarmerPlugin.getInstance().gui().adminGive(sender,target);
        return true;
    }
    @Override public List<String> tabComplete(CommandSender sender,String[] args){return Collections.emptyList();}
}
