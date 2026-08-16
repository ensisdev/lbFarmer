package com.lbfarmer.gui;

import com.lbfarmer.api.event.*;
import com.lbfarmer.config.LevelsConfig;
import com.lbfarmer.config.MainConfig;
import com.lbfarmer.config.ItemConfig;
import com.lbfarmer.farmer.*;
import com.lbfarmer.gui.framework.ClickGuard;
import com.lbfarmer.hook.economy.EconomyHook;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import java.util.*;

/** Synchronous mutation boundary used by GUI actions. Caller must run on the player's scheduler. */
public final class FarmerTransactions {
    private final FarmerManager farmers; private final LevelsConfig levels; private final EconomyHook economy; private final ClickGuard guard; private final SellService sellService;
    public FarmerTransactions(FarmerManager farmers,LevelsConfig levels,EconomyHook economy,ClickGuard guard,ItemConfig items,MainConfig main){
        this.farmers=Objects.requireNonNull(farmers);this.levels=Objects.requireNonNull(levels);this.economy=Objects.requireNonNull(economy);this.guard=Objects.requireNonNull(guard);
        this.sellService=new SellService(items,economy,main);
    }
    public BuyResult buy(Player player,String region,double price){
        String lock="buy";
        if(!guard.acquire(player.getUniqueId(),lock))return BuyResult.fail(null,"A purchase is already in progress.");
        try{
            if(!Double.isFinite(price)||price<0)return BuyResult.fail(null,"Invalid purchase price.");
            EconomyHook.TransactionResult debit=economy.withdraw(player.getUniqueId(),price);
            if(!debit.successful())return BuyResult.fail(null,debit.message());
            Farmer farmer=null;
            try{
                var l=player.getLocation();
                farmer=farmers.createFarmer(player.getUniqueId(),l.getWorld().getUID(),l.getWorld().getName(),region,l.getX(),l.getY(),l.getZ(),levels.getLevel(1));
                Bukkit.getPluginManager().callEvent(new FarmerCreateEvent(farmer));
                return BuyResult.ok(farmer,"Farmer created.");
            }catch(RuntimeException ex){
                if(farmer!=null)farmers.remove(farmer.getId());
                EconomyHook.TransactionResult refund=economy.deposit(player.getUniqueId(),price);
                return BuyResult.fail(null,refund.successful()?"Creation failed; payment refunded.":"Creation failed and automatic refund failed. Contact an administrator.");
            }
        }finally{guard.release(player.getUniqueId(),lock);}
    }
    /** Result of a purchase, carrying the created farmer when successful. */
    public record BuyResult(boolean successful,String message,Farmer farmer){
        public static BuyResult ok(Farmer farmer,String m){return new BuyResult(true,m,farmer);}
        public static BuyResult fail(Farmer farmer,String m){return new BuyResult(false,m,farmer);}
    }
    public Result upgrade(Player player,Farmer farmer){String lock="upgrade:"+farmer.getId();if(!guard.acquire(player.getUniqueId(),lock))return Result.fail("An upgrade is already in progress.");try{Farmer current=farmers.getFarmer(farmer.getId());if(current==null||!current.getOwnerId().equals(player.getUniqueId()))return Result.fail("Only the owner can upgrade this farmer.");FarmerLevel old=current.getLevel(),next;try{next=levels.getLevel(old.level()+1);}catch(IllegalArgumentException ex){return Result.fail("This farmer is already at the maximum level.");}if(!next.permission().isBlank()&&!player.hasPermission(next.permission()))return Result.fail("You do not have permission for that level.");double price=old.upgradePrice();EconomyHook.TransactionResult debit=economy.withdraw(player.getUniqueId(),price);if(!debit.successful())return Result.fail(debit.message());try{current.setLevel(next);Bukkit.getPluginManager().callEvent(new FarmerLevelUpEvent(current));return Result.ok("Farmer upgraded.");}catch(RuntimeException ex){current.setLevel(old);EconomyHook.TransactionResult refund=economy.deposit(player.getUniqueId(),price);return Result.fail(refund.successful()?"Upgrade failed; payment refunded.":"Upgrade failed and automatic refund failed. Contact an administrator.");}}finally{guard.release(player.getUniqueId(),lock);}}
    /** Atomic sale of the entire storage, priced from the item configuration. */
    public Result sell(Player player,Farmer farmer){
        String lock="sell:"+farmer.getId();
        if(!guard.acquire(player.getUniqueId(),lock))return Result.fail("A sale is already in progress.");
        try{
            Farmer current=farmers.getFarmer(farmer.getId());
            FarmerRole role=current==null?null:current.roleOf(player.getUniqueId());
            if(current==null||role==null||!role.includes(FarmerRole.MEMBER))return Result.fail("You may not sell this farmer's storage.");
            Optional<SellService.Sale> sale=sellService.sellAll(player,current);
            return sale.map(s->Result.ok("Sold storage for "+String.format(Locale.US,"%.2f",s.net())+"."))
                    .orElseGet(()->Result.fail("No priced items are available to sell."));
        }finally{guard.release(player.getUniqueId(),lock);}
    }
    public record Result(boolean successful,String message){public static Result ok(String m){return new Result(true,m);}public static Result fail(String m){return new Result(false,m);}}
}
