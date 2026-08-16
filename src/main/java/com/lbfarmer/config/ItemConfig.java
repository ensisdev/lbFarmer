package com.lbfarmer.config;

import org.bukkit.configuration.file.FileConfiguration;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Immutable, validated view of {@code items.yml}: the default sell price and
 * per-item prices. Keys are normalized to lowercase (material names or custom
 * item ids) for lookups.
 */
public final class ItemConfig {
    private final double defaultPrice; private final Map<String,Double> prices;

    public ItemConfig(FileConfiguration c){
        Objects.requireNonNull(c);
        defaultPrice=Math.max(0,c.getDouble("default-price",0));
        Map<String,Double> parsed=new TreeMap<>();
        org.bukkit.configuration.ConfigurationSection root=c.getConfigurationSection("prices");
        if(root!=null)for(String key:root.getKeys(false)){
            double value=c.getDouble("prices."+key,0);
            if(value>0)parsed.put(normalize(key),value);
        }
        prices=Map.copyOf(parsed);
    }

    public double defaultPrice(){return defaultPrice;}

    /** Returns the explicit price for a key, or the configured default price. */
    public double price(String key){
        Double explicit=prices.get(normalize(key));
        return explicit!=null?explicit:defaultPrice;
    }

    /** Returns whether a key is sellable (explicitly priced or default price > 0). */
    public boolean sellable(String key){
        return prices.containsKey(normalize(key))||defaultPrice>0;
    }

    /** All explicitly priced keys. */
    public Map<String,Double> prices(){return prices;}

    public static String normalize(String key){
        String result=Objects.requireNonNull(key).trim().toLowerCase(Locale.ROOT);
        if(result.isEmpty())throw new IllegalArgumentException("empty item key");
        return result;
    }
}