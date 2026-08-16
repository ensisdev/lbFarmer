package com.lbfarmer.config;

import com.lbfarmer.farmer.FarmerLevel;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import java.util.Map;
import java.util.TreeMap;

/** Validated farmer-level catalogue. */
public final class LevelsConfig {
    private final Map<Integer,FarmerLevel> levels;
    public LevelsConfig(FileConfiguration config){ConfigurationSection root=config.getConfigurationSection("levels");if(root==null)throw new IllegalArgumentException("levels section is missing");Map<Integer,FarmerLevel> parsed=new TreeMap<>();for(String key:root.getKeys(false)){int n;try{n=Integer.parseInt(key);}catch(NumberFormatException e){throw new IllegalArgumentException("invalid level key: "+key,e);}String p="levels."+key+".";parsed.put(n,new FarmerLevel(n,config.getLong(p+"capacity"),config.getDouble(p+"upgrade-price"),config.getString(p+"permission",""),config.getDouble(p+"tax-rate")));}if(parsed.isEmpty()||!parsed.containsKey(1))throw new IllegalArgumentException("level 1 is required");levels=Map.copyOf(parsed);}
    public FarmerLevel getLevel(int level){FarmerLevel result=levels.get(level);if(result==null)throw new IllegalArgumentException("unknown level: "+level);return result;}
    public Map<Integer,FarmerLevel> all(){return levels;}
}
