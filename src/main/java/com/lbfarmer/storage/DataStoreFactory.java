package com.lbfarmer.storage;

import com.lbfarmer.config.LevelsConfig;
import com.lbfarmer.config.MainConfig;
import org.bukkit.plugin.java.JavaPlugin;

/** Builds the configured {@link DataStore} implementation. */
public final class DataStoreFactory {
    private DataStoreFactory(){}

    public static DataStore create(JavaPlugin plugin,MainConfig config,LevelsConfig levels){
        DataStore store=config.storageType().equals("mysql")
                ?new MySQLDataStore(levels,config)
                :new YamlDataStore(plugin,levels);
        store.init();
        return store;
    }
}