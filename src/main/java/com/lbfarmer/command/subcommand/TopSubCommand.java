package com.lbfarmer.command.subcommand;

import com.lbfarmer.LbFarmerPlugin;
import com.lbfarmer.util.MessageUtil;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Opens the richest-farmers leaderboard. */
public class TopSubCommand implements SubCommand {
    @Override public boolean execute(CommandSender sender,String[] args){
        if(!(sender instanceof Player player)){sender.sendMessage(MessageUtil.prefixed(LbFarmerPlugin.getInstance().configs().lang().get("top.players-only"),Map.of()));return true;}
        if(!player.hasPermission("lbfarmer.top")){player.sendMessage(MessageUtil.prefixed(LbFarmerPlugin.getInstance().configs().lang().get("general.no-permission"),Map.of()));return true;}
        LbFarmerPlugin.getInstance().gui().openTop(player);
        return true;
    }
    @Override public List<String> tabComplete(CommandSender sender,String[] args){return Collections.emptyList();}
}
