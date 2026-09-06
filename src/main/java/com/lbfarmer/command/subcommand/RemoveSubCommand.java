package com.lbfarmer.command.subcommand;

import com.lbfarmer.LbFarmerPlugin;
import com.lbfarmer.util.MessageUtil;
import org.bukkit.command.CommandSender;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Removes a farmer owned by any player, optionally by farmer id. */
public class RemoveSubCommand implements SubCommand {
    @Override public boolean execute(CommandSender sender,String[] args){
        if(!sender.hasPermission("lbfarmer.admin.remove")){sender.sendMessage(MessageUtil.prefixed(LbFarmerPlugin.getInstance().configs().lang().get("general.no-permission"),Map.of()));return true;}
        if(args.length<1){sender.sendMessage(MessageUtil.prefixed("<yellow>Usage: /lbf remove <player> [id]</yellow>",Map.of()));return true;}
        LbFarmerPlugin.getInstance().gui().adminRemove(sender,args[0],args.length>=2?args[1]:null);
        return true;
    }
    @Override public List<String> tabComplete(CommandSender sender,String[] args){return Collections.emptyList();}
}
