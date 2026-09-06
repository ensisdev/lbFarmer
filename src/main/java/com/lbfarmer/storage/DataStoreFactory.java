package com.lbfarmer.storage;

import com.lbfarmer.config.LevelsConfig;
import com.lbfarmer.config.MainConfig;
import org.bukkit.plugin.java.JavaPlugin;

/** Builds the configured {@link DataStore} implementation. */
public final class DataStoreFactory {
    private DataStoreFactory(){}

    public static DataStore create(JavaPlugin plugin,MainConfig config,LevelsConfig levels){
        String type=config.storageType();
        DataStore store=switch(type){
            case "mysql"->new MySQLDataStore(levels,config);
            case "sqlite"->new SqliteDataStore(plugin,levels);
            default->new YamlDataStore(plugin,levels);
        };
        store.init();
        return store;
    }
}