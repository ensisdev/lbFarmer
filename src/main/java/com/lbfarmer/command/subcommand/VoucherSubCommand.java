package com.lbfarmer.command.subcommand;

import com.lbfarmer.LbFarmerPlugin;
import com.lbfarmer.util.MessageUtil;
import com.lbfarmer.voucher.FarmerItems;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Gives tagged farmer voucher items to an online player. */
public class VoucherSubCommand implements SubCommand {
    @Override public boolean execute(CommandSender sender,String[] args){
        LbFarmerPlugin plugin=LbFarmerPlugin.getInstance();
        if(!sender.hasPermission("lbfarmer.admin.voucher")){sender.sendMessage(MessageUtil.prefixed(plugin.configs().lang().get("general.no-permission"),Map.of()));return true;}
        if(args.length<1){sender.sendMessage(MessageUtil.prefixed(plugin.configs().lang().get("admin.voucher-usage"),Map.of()));return true;}
        Player target=Bukkit.getPlayerExact(args[0]);
        if(target==null){sender.sendMessage(MessageUtil.prefixed(plugin.configs().lang().get("admin.player-offline"),Map.of("player",args[0])));return true;}
        int amount=1;
        if(args.length>=2){try{amount=Integer.parseInt(args[1]);}catch(NumberFormatException e){sender.sendMessage(MessageUtil.prefixed(plugin.configs().lang().get("admin.voucher-invalid-amount"),Map.of("amount",args[1])));return true;}if(amount<1||amount>64){sender.sendMessage(MessageUtil.prefixed(plugin.configs().lang().get("admin.voucher-invalid-amount"),Map.of("amount",args[1])));return true;}}
        int level=1;
        if(args.length>=3){try{level=Integer.parseInt(args[2]);}catch(NumberFormatException e){sender.sendMessage(MessageUtil.prefixed(plugin.configs().lang().get("admin.voucher-invalid-level"),Map.of("level",args[2])));return true;}if(level<1){sender.sendMessage(MessageUtil.prefixed(plugin.configs().lang().get("admin.voucher-invalid-level"),Map.of("level",args[2])));return true;}}
        int clamped=FarmerItems.clampLevel(plugin,level);
        ItemStack item=FarmerItems.voucher(plugin,clamped);
        item.setAmount(amount);
        for(ItemStack leftover:target.getInventory().addItem(item).values())target.getWorld().dropItemNaturally(target.getLocation(),leftover);
        sender.sendMessage(MessageUtil.prefixed(plugin.configs().lang().get("admin.voucher-given"),Map.of("player",target.getName(),"amount",String.valueOf(amount),"level",String.valueOf(clamped))));
        target.sendMessage(MessageUtil.prefixed(plugin.configs().lang().get("admin.voucher-received"),Map.of("amount",String.valueOf(amount),"level",String.valueOf(clamped))));
        return true;
    }
    @Override public List<String> tabComplete(CommandSender sender,String[] args){
        if(args.length==1&&sender.hasPermission("lbfarmer.admin.voucher"))return Bukkit.getOnlinePlayers().stream().map(Player::getName).filter(n->n.toLowerCase(Locale.ROOT).startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
        return List.of();
    }
}
