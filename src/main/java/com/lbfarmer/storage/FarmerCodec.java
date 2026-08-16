package com.lbfarmer.storage;

import com.lbfarmer.config.LevelsConfig;
import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.farmer.FarmerRole;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.time.Instant;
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
        f.getUsers().forEach((id,u)->y.set("users."+id,u.role().name()));
        f.getStock().forEach((k,v)->y.set("stock."+k,v));
        for(String module:f.getEnabledModules())y.set("modules."+module,true);
        return y.saveToString();
    }

    /** Deserializes a farmer from a YAML document string. */
    public Farmer deserialize(String payload){
        Objects.requireNonNull(payload,"payload");
        YamlConfiguration y=YamlConfiguration.loadConfiguration(new java.io.StringReader(payload));
        int schema=y.getInt("schema-version",0);
        if(schema!=SchemaVersion.CURRENT)throw new IllegalStateException("Unsupported schema "+schema);
        Farmer f=new Farmer(uuid(y,"id"),uuid(y,"owner"),uuid(y,"world.id"),y.getString("world.name",""),y.getString("region",""),
                y.getDouble("location.x"),y.getDouble("location.y"),y.getDouble("location.z"),
                levels.getLevel(y.getInt("level",1)),y.getBoolean("collecting",true),Instant.ofEpochMilli(y.getLong("created-at")));
        if(y.getConfigurationSection("users")!=null)for(String key:y.getConfigurationSection("users").getKeys(false))
            f.restoreUser(UUID.fromString(key),FarmerRole.valueOf(y.getString("users."+key)));
        if(y.getConfigurationSection("stock")!=null)for(String key:y.getConfigurationSection("stock").getKeys(false))
            f.restoreStock(key,y.getLong("stock."+key));
        if(y.getConfigurationSection("modules")!=null)for(String key:y.getConfigurationSection("modules").getKeys(false))
            if(y.getBoolean("modules."+key,false))f.restoreModule(key);
        f.clearDirty();
        return f;
    }

    private static UUID uuid(YamlConfiguration y,String path){return UUID.fromString(Objects.requireNonNull(y.getString(path),"missing "+path));}
}