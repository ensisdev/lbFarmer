package com.lbfarmer.storage.migration;

import java.util.Map;
import java.util.TreeMap;

/**
 * Registers and runs the chain of {@link DataMigrator} instances required to
 * bring stored data up to the current schema version.
 */
public class MigrationRegistry {
    private final Map<Integer,DataMigrator> migrations=new TreeMap<>();

    /** Registers a migrator, keyed by its source version. */
    public void register(DataMigrator migrator){
        if(migrator!=null)migrations.put(migrator.fromVersion(),migrator);
    }

    /** @return the highest target version reachable by the registered chain, or 0. */
    public int targetVersion(){
        return migrations.values().stream().mapToInt(DataMigrator::toVersion).max().orElse(0);
    }

    /**
     * Runs all migrations needed to reach the target version, in order.
     *
     * @param currentVersion the current stored schema version.
     * @param targetVersion  the desired schema version.
     */
    public void runMigrations(int currentVersion,int targetVersion){
        if(currentVersion>=targetVersion)return;
        int version=currentVersion;
        while(version<targetVersion){
            DataMigrator migrator=migrations.get(version);
            if(migrator==null)throw new IllegalStateException("No migrator registered from schema "+version+" to "+targetVersion);
            if(migrator.toVersion()<=version)throw new IllegalStateException("Migrator chain is stuck at schema "+version);
            migrator.migrate();
            version=migrator.toVersion();
        }
        if(version!=targetVersion)throw new IllegalStateException("Migrator chain ended at "+version+" instead of "+targetVersion);
    }
}