package com.lbfarmer.command.subcommand;

import com.lbfarmer.LbFarmerPlugin;
import com.lbfarmer.api.event.FarmerRoleChangeEvent;
import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.farmer.FarmerRole;
import com.lbfarmer.util.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Invites a player to the sender's farmer as coop or member. */
public class InviteSubCommand implements SubCommand {
    @Override public boolean execute(CommandSender sender,String[] args){
        if(!(sender instanceof Player player)){sender.sendMessage(MessageUtil.prefixed("<red>Only players can invite to a farmer.</red>",Map.of()));return true;}
        var plugin=LbFarmerPlugin.getInstance();
        if(!player.hasPermission("lbfarmer.role.invite")){player.sendMessage(MessageUtil.prefixed(plugin.configs().lang().get("general.no-permission"),Map.of()));return true;}
        if(args.length<1){player.sendMessage(MessageUtil.prefixed(plugin.configs().lang().get("invite.usage"),Map.of()));return true;}
        List<Farmer> owned=plugin.farmers().findByOwner(player.getUniqueId());
        if(owned.isEmpty()){player.sendMessage(MessageUtil.prefixed(plugin.configs().lang().get("invite.no-farmer"),Map.of()));return true;}
        Farmer farmer=owned.get(0);
        OfflinePlayer target=Bukkit.getOfflinePlayer(args[0]);
        if(!target.isOnline()&&!target.hasPlayedBefore()){player.sendMessage(MessageUtil.prefixed(plugin.configs().lang().get("invite.unknown-player"),Map.of("player",args[0])));return true;}
        String targetName=name(target,args[0]);
        if(target.getUniqueId().equals(farmer.getOwnerId())){player.sendMessage(MessageUtil.prefixed(plugin.configs().lang().get("invite.is-owner"),Map.of("player",targetName)));return true;}
        if(farmer.roleOf(target.getUniqueId())!=null){player.sendMessage(MessageUtil.prefixed(plugin.configs().lang().get("invite.already-member"),Map.of("player",targetName)));return true;}
        int maxUsers=maxUsers(player);
        if(farmer.getUsers().size()>=maxUsers){player.sendMessage(MessageUtil.prefixed("<red>Farmer user limit reached (<white>"+maxUsers+"</white>). Permission: lbfarmer.users.&lt;n&gt;</red>",Map.of()));return true;}
        FarmerRole role=FarmerRole.COOP;
        if(args.length>=2){
            String input=args[1].toLowerCase(Locale.ROOT);
            if(input.equals("coop"))role=FarmerRole.COOP;
            else if(input.equals("member"))role=FarmerRole.MEMBER;
            else{player.sendMessage(MessageUtil.prefixed(plugin.configs().lang().get("invite.invalid-role"),Map.of("role",args[1])));return true;}
        }
        FarmerRoleChangeEvent event=new FarmerRoleChangeEvent(farmer,target.getUniqueId(),null,role,player.getUniqueId());
        Bukkit.getPluginManager().callEvent(event);
        if(event.isCancelled())return true;
        farmer.setUser(target.getUniqueId(),role);
        player.sendMessage(MessageUtil.prefixed(plugin.configs().lang().get("invite.success"),Map.of("player",targetName,"role",role.name().toLowerCase(Locale.ROOT))));
        return true;
    }
    private static String name(OfflinePlayer target,String fallback){String n=target.getName();return n==null||n.isBlank()?fallback:n;}
    /** Best user cap from lbfarmer.users.<n> permissions (Farmer-v6 farmer.user.<n> parity); default 3. */
    public static int maxUsers(Player player){
        int best=3;
        for(var info:player.getEffectivePermissions()){
            String node=info.getPermission();
            if(node==null)continue;
            int n=parseSuffix(node,"lbfarmer.users.");
            if(n<0)n=parseSuffix(node,"farmer.user.");
            if(n>0)best=Math.max(best,n);
        }
        return best;
    }
    private static int parseSuffix(String node,String prefix){
        if(!node.regionMatches(true,0,prefix,0,prefix.length()))return -1;
        try{return Integer.parseInt(node.substring(prefix.length()).trim());}catch(NumberFormatException e){return -1;}
    }
    @Override public List<String> tabComplete(CommandSender sender,String[] args){
        if(args.length==1){
            String prefix=args[0].toLowerCase(Locale.ROOT);
            List<String> names=new ArrayList<>();
            for(Player online:Bukkit.getOnlinePlayers())if(online.getName().toLowerCase(Locale.ROOT).startsWith(prefix))names.add(online.getName());
            for(OfflinePlayer offline:Bukkit.getOfflinePlayers()){String n=offline.getName();if(n!=null&&!names.contains(n)&&n.toLowerCase(Locale.ROOT).startsWith(prefix))names.add(n);}
            return names;
        }
        if(args.length==2)return List.of("coop","member");
        return Collections.emptyList();
    }
}
