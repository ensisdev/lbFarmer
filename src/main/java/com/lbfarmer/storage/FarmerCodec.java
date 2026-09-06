package com.lbfarmer.storage;

import com.lbfarmer.config.LevelsConfig;
import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.farmer.FarmerRole;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Shared (de)serialization of a {@link Farmer} to a YAML blob. Used by both
 * the file-backed and database-backed stores so the persisted format is
 * identical regardless of the storage type.
 */
public final class FarmerCodec {
    private final LevelsConfig levels;

    public FarmerCodec(LevelsConfig levels){this.levels=Objects.requireNonNull(levels);}

    /** Serializes a farmer to a YAML document string. */
    public String serialize(Farmer f){
        YamlConfiguration y=new YamlConfiguration();
        y.set("schema-version",SchemaVersion.CURRENT);
        y.set("id",f.getId().toString());
        y.set("owner",f.getOwnerId().toString());
        y.set("world.id",f.getWorldId().toString());
        y.set("world.name",f.getWorldName());
        y.set("region",f.getRegionId());
        y.set("location.x",f.getX());
        y.set("location.y",f.getY());
        y.set("location.z",f.getZ());
        y.set("level",f.getLevel().level());
        y.set("collecting",f.isCollecting());
        y.set("created-at",f.getCreatedAt().toEpochMilli());
        y.set("last-full-notified-at",f.getLastFullNotifiedAt());
        if(!f.getName().isBlank())y.set("name",f.getName());
        y.set("stats.total-earned",f.getTotalEarned());
        y.set("stats.items-sold",f.getItemsSold());
        f.getUsers().forEach((id,u)->y.set("users."+id,u.role().name()));
        f.getStock().forEach((k,v)->y.set("stock."+k,v));
        for(String module:f.getEnabledModules())y.set("modules."+module,true);
        y.set("xp",f.getStoredXp());
        y.set("appearance.entity",f.getEntityType());
        y.set("appearance.baby",f.isBaby());
        y.set("appearance.profession",f.getProfession());
        y.set("appearance.glowing",f.isGlowing());
        y.set("appearance.glow-color",f.getGlowColor());
        f.getProductLevels().forEach((k,v)->y.set("products."+k+".level",v));
        f.getModuleAttributes().forEach((k,v)->y.set("attributes."+k,v));
        f.getRankPermissions().forEach((rank,perms)->y.set("ranks."+rank,new java.util.ArrayList<>(perms)));
        int li=0;
        for(com.lbfarmer.farmer.FarmerLog log:f.getLogs()){
            String p="logs."+li+".";
            y.set(p+"id",log.id().toString());
            y.set(p+"actor",log.actor()==null?"":log.actor().toString());
            y.set(p+"type",log.type().name());
            y.set(p+"detail",log.detail());
            y.set(p+"at",log.createdAt().toEpochMilli());
            li++;
        }
        if(f.production().total()>0){
            y.set("production.anchor",f.production().anchorMinute());
            List<Long> buckets=new ArrayList<>(com.lbfarmer.farmer.ProductionWindow.MINUTES);
            for(long value:f.production().buckets())buckets.add(value);
            y.set("production.buckets",buckets);
        }
        return y.saveToString();
    }

    /** Deserializes a farmer from a YAML document string. */
    public Farmer deserialize(String payload){
        Objects.requireNonNull(payload,"payload");
        if(payload.isBlank())throw new IllegalArgumentException("blank payload");
        YamlConfiguration y=YamlConfiguration.loadConfiguration(new java.io.StringReader(payload));
        int schema=y.getInt("schema-version",0);
        if(schema<SchemaVersion.INITIAL||schema>SchemaVersion.CURRENT)throw new IllegalStateException("Unsupported schema "+schema);
        Farmer f=new Farmer(uuid(y,"id"),uuid(y,"owner"),uuid(y,"world.id"),y.getString("world.name",""),y.getString("region",""),
                y.getDouble("location.x"),y.getDouble("location.y"),y.getDouble("location.z"),
                levels.getLevel(y.getInt("level",1)),y.getBoolean("collecting",true),Instant.ofEpochMilli(y.getLong("created-at")));
        if(y.getConfigurationSection("users")!=null)for(String key:y.getConfigurationSection("users").getKeys(false))
            f.restoreUser(UUID.fromString(key),FarmerRole.valueOf(y.getString("users."+key)));
        if(y.getConfigurationSection("stock")!=null)for(String key:y.getConfigurationSection("stock").getKeys(false))
            f.restoreStock(key,y.getLong("stock."+key));
        if(y.getConfigurationSection("modules")!=null)for(String key:y.getConfigurationSection("modules").getKeys(false))
            if(y.getBoolean("modules."+key,false))f.restoreModule(key);
        if(y.getConfigurationSection("production")!=null){
            List<Long> values=y.getLongList("production.buckets");
            long[] buckets=new long[values.size()];
            for(int i=0;i<values.size();i++)buckets[i]=values.get(i);
            f.restoreProduction(y.getLong("production.anchor",-1L),buckets);
        }
        f.setLastFullNotifiedAt(y.getLong("last-full-notified-at",0L));
        f.restoreName(y.getString("name",""));
        f.restoreStats(y.getDouble("stats.total-earned",0.0),y.getLong("stats.items-sold",0L));
        f.restoreXp(y.getDouble("xp",0.0));
        if(y.getConfigurationSection("appearance")!=null)
            f.restoreAppearance(y.getString("appearance.entity","VILLAGER"),y.getBoolean("appearance.baby",false),
                    y.getString("appearance.profession","FARMER"),y.getBoolean("appearance.glowing",false),
                    y.getString("appearance.glow-color","BLUE"));
        if(y.getConfigurationSection("products")!=null)for(String key:y.getConfigurationSection("products").getKeys(false))
            f.restoreProductLevel(key,y.getInt("products."+key+".level",0));
        if(y.getConfigurationSection("attributes")!=null)for(String key:y.getConfigurationSection("attributes").getKeys(false)){
            int dot=key.indexOf('.');
            if(dot>0)f.restoreModuleAttribute(key.substring(0,dot),key.substring(dot+1),y.getString("attributes."+key,""));
        }
        if(y.getConfigurationSection("ranks")!=null)for(String key:y.getConfigurationSection("ranks").getKeys(false))
            f.restoreRankPermission(key,new java.util.HashSet<>(y.getStringList("ranks."+key)));
        if(y.getConfigurationSection("logs")!=null)for(String key:y.getConfigurationSection("logs").getKeys(false)){
            try{
                String p="logs."+key+".";
                java.util.UUID lid=java.util.UUID.fromString(y.getString(p+"id",java.util.UUID.randomUUID().toString()));
                String actorRaw=y.getString(p+"actor","");
                java.util.UUID actor=actorRaw==null||actorRaw.isBlank()?null:java.util.UUID.fromString(actorRaw);
                com.lbfarmer.farmer.FarmerLog.LogType t=com.lbfarmer.farmer.FarmerLog.LogType.valueOf(y.getString(p+"type","CREATE"));
                f.restoreLog(new com.lbfarmer.farmer.FarmerLog(lid,actor,t,y.getString(p+"detail",""),Instant.ofEpochMilli(y.getLong(p+"at",System.currentTimeMillis()))));
            }catch(Exception ignored){}
        }
        f.clearDirty();
        if(schema<SchemaVersion.CURRENT)f.markDirty();
        return f;
    }

    private static UUID uuid(YamlConfiguration y,String path){return UUID.fromString(Objects.requireNonNull(y.getString(path),"missing "+path));}
}