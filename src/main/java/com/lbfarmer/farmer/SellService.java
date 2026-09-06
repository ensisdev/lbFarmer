package com.lbfarmer.farmer;

import com.lbfarmer.api.event.FarmerSellEvent;
import com.lbfarmer.config.ItemConfig;
import com.lbfarmer.config.MainConfig;
import com.lbfarmer.config.ProductConfig;
import com.lbfarmer.hook.economy.EconomyHook;
import com.lbfarmer.hook.price.PriceHook;
import com.lbfarmer.util.EconomyUtil;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Atomic sell boundary shared by the GUI and the AutoSell module. Stock is
 * removed first, then the seller is credited; on failure the exact removed
 * snapshot is restored so nothing can be lost or duplicated. Works with
 * offline sellers, and pays the configured tax account when enabled.
 */
public final class SellService {
    private volatile ItemConfig items; private final EconomyHook economy; private final MainConfig config;
    private volatile ProductConfig products; private volatile PriceHook prices;

    public SellService(ItemConfig items,EconomyHook economy,MainConfig config){
        this.items=Objects.requireNonNull(items); this.economy=Objects.requireNonNull(economy); this.config=Objects.requireNonNull(config);
    }

    public void setProducts(ProductConfig products){this.products=products;}
    public void setPrices(PriceHook prices){this.prices=prices;}
    public void setItems(ItemConfig items){this.items=items;}

    /** Result of a sale. */
    public record Sale(long amount,double gross,double tax,double net){}

    /**
     * Sells the entire storage of a farmer on behalf of a player (online or offline).
     *
     * @param seller the seller
     * @param farmer the farmer
     * @return the sale result, or empty when nothing was sold
     */
    public Optional<Sale> sellAll(OfflinePlayer seller,Farmer farmer){
        if(seller==null||farmer==null)return Optional.empty();
        Map<String,Long> snapshot=farmer.getStock();
        if(snapshot.isEmpty())return Optional.empty();
        Map<String,Long> sellable=new java.util.HashMap<>();
        for(Map.Entry<String,Long> e:snapshot.entrySet())if(isSellable(e.getKey()))sellable.put(e.getKey(),e.getValue());
        if(sellable.isEmpty())return Optional.empty();
        Map<String,Long> removed=farmer.takeStock(sellable);
        if(removed.isEmpty())return Optional.empty();
        double gross=0;
        for(Map.Entry<String,Long> e:removed.entrySet()){
            double price=unitPrice(e.getKey(),farmer);
            if(price<=0)continue;
            gross+=price*e.getValue();
        }
        if(gross<=0){farmer.restoreStock(removed);return Optional.empty();}
        if(config.sellMultiplierEnabled())gross*=sellMultiplier(seller);
        double taxRate=farmer.getLevel().taxRate();
        double discount=taxDiscount(seller);
        double effectiveRate=Math.max(0,taxRate*(1-discount));
        double tax=gross*effectiveRate;
        double net=gross-tax;
        if(!EconomyUtil.valid(net)||net<=0){farmer.restoreStock(removed);return Optional.empty();}
        EconomyHook.TransactionResult credit=economy.deposit(seller.getUniqueId(),net);
        if(!credit.successful()){
            farmer.restoreStock(removed);
            return Optional.empty();
        }
        payTax(tax);
        Bukkit.getPluginManager().callEvent(new FarmerSellEvent(farmer,net));
        long amount=removed.values().stream().mapToLong(Long::longValue).sum();
        farmer.recordSale(amount,net);
        farmer.addLog(FarmerLog.now(seller.getUniqueId(),FarmerLog.LogType.SALE,"sold "+amount+" for "+net));
        return Optional.of(new Sale(amount,gross,tax,net));
    }

    /** Sells stored XP at the configured unit price minus tax. */
    public Optional<Sale> sellXp(OfflinePlayer seller,Farmer farmer){
        if(seller==null||farmer==null)return Optional.empty();
        double available=farmer.getStoredXp();
        if(available<=0)return Optional.empty();
        double taken=farmer.takeStoredXp(available);
        if(taken<=0)return Optional.empty();
        double gross=taken*config.xpUnitPrice();
        double tax=gross*config.xpTax()*(1-taxDiscount(seller));
        double net=gross-tax;
        if(!EconomyUtil.valid(net)||net<=0){farmer.addStoredXp(taken);return Optional.empty();}
        if(!economy.deposit(seller.getUniqueId(),net).successful()){farmer.addStoredXp(taken);return Optional.empty();}
        payTax(tax);
        farmer.recordSale(0,net);
        farmer.addLog(FarmerLog.now(seller.getUniqueId(),FarmerLog.LogType.XP_SALE,"sold "+taken+" xp for "+net));
        return Optional.of(new Sale((long)taken,gross,tax,net));
    }

    private boolean isSellable(String key){
        PriceHook hook=prices;
        if(hook!=null&&hook.isAvailable())return hook.sellable(key);
        ProductConfig pc=products;
        if(pc!=null&&pc.product(key)!=null)return pc.sellable(key);
        return items.sellable(key);
    }

    private double unitPrice(String key,Farmer farmer){
        PriceHook hook=prices;
        if(hook!=null&&hook.isAvailable()){
            double v=hook.price(key);
            if(v>0)return v;
        }
        ProductConfig pc=products;
        if(pc!=null&&pc.product(key)!=null)return pc.unitPrice(key,farmer.productLevel(key),items.price(key));
        return items.price(key);
    }

    /** Best tax discount from lbfarmer.taxdiscount.<percent> / uxmfarmer.taxdiscount.<percent>. */
    private static double taxDiscount(OfflinePlayer seller){
        if(!(seller instanceof Player player))return 0.0;
        int best=0;
        for(var info:player.getEffectivePermissions()){
            String node=info.getPermission();
            if(node==null)continue;
            int pct=parseSuffix(node,"lbfarmer.taxdiscount.");
            if(pct<0)pct=parseSuffix(node,"uxmfarmer.taxdiscount.");
            if(pct>0)best=Math.max(best,Math.min(100,pct));
        }
        return best/100.0;
    }

    /** Best upgrade discount from lbfarmer.upgradediscount.<percent>. */
    public static double upgradeDiscount(OfflinePlayer seller){
        if(!(seller instanceof Player player))return 0.0;
        int best=0;
        for(var info:player.getEffectivePermissions()){
            String node=info.getPermission();
            if(node==null)continue;
            int pct=parseSuffix(node,"lbfarmer.upgradediscount.");
            if(pct<0)pct=parseSuffix(node,"uxmfarmer.upgradediscount.");
            if(pct>0)best=Math.max(best,Math.min(100,pct));
        }
        return best/100.0;
    }

    private static int parseSuffix(String node,String prefix){
        if(!node.regionMatches(true,0,prefix,0,prefix.length()))return -1;
        try{return Integer.parseInt(node.substring(prefix.length()).trim());}catch(NumberFormatException e){return -1;}
    }

    /** Best sell multiplier granted by lbfarmer.sellmultiplier.&lt;percent&gt; permissions; never below 100%. */
    private static double sellMultiplier(OfflinePlayer seller){
        if(!(seller instanceof Player player))return 1.0;
        int best=100;
        for(var info:player.getEffectivePermissions()){
            String node=info.getPermission();
            if(node==null||!node.regionMatches(true,0,"lbfarmer.sellmultiplier.",0,24))continue;
            try{best=Math.max(best,Integer.parseInt(node.substring(24).trim()));}catch(NumberFormatException ignored){}
        }
        return best/100.0;
    }

    private void payTax(double tax){
        if(!config.taxEnabled()||!EconomyUtil.valid(tax)||tax<=0)return;
        String account=config.taxAccount();
        if(account==null||account.isBlank())return;
        UUID uuid=parseUuid(account);
        OfflinePlayer receiver=uuid!=null?Bukkit.getOfflinePlayer(uuid):Bukkit.getOfflinePlayer(account);
        economy.deposit(receiver.getUniqueId(),tax);
    }

    private static UUID parseUuid(String value){
        try{return UUID.fromString(value);}catch(IllegalArgumentException e){return null;}
    }
}