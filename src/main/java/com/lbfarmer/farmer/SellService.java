package com.lbfarmer.farmer;

import com.lbfarmer.api.event.FarmerSellEvent;
import com.lbfarmer.config.ItemConfig;
import com.lbfarmer.config.MainConfig;
import com.lbfarmer.hook.economy.EconomyHook;
import com.lbfarmer.util.EconomyUtil;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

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
    private final ItemConfig items; private final EconomyHook economy; private final MainConfig config;

    public SellService(ItemConfig items,EconomyHook economy,MainConfig config){
        this.items=Objects.requireNonNull(items); this.economy=Objects.requireNonNull(economy); this.config=Objects.requireNonNull(config);
    }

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
        double gross=0;
        for(Map.Entry<String,Long> e:snapshot.entrySet())if(items.sellable(e.getKey()))gross+=items.price(e.getKey())*e.getValue();
        double tax=gross*farmer.getLevel().taxRate();
        double net=EconomyUtil.afterTax(gross,farmer.getLevel().taxRate());
        if(!EconomyUtil.valid(net)||net<=0)return Optional.empty();
        Map<String,Long> removed=farmer.takeStock(snapshot);
        if(removed.isEmpty())return Optional.empty();
        EconomyHook.TransactionResult credit=economy.deposit(seller.getUniqueId(),net);
        if(!credit.successful()){
            farmer.restoreStock(removed);
            return Optional.empty();
        }
        payTax(tax);
        Bukkit.getPluginManager().callEvent(new FarmerSellEvent(farmer,net));
        long amount=removed.values().stream().mapToLong(Long::longValue).sum();
        return Optional.of(new Sale(amount,gross,tax,net));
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