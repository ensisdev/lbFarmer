package com.lbfarmer.storage.migration;

import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.storage.DataStore;
import com.lbfarmer.storage.SchemaVersion;

import java.util.Objects;

/**
 * Rewrites farmers that were loaded from a legacy payload with the current
 * schema. The codec loads old schemas tolerantly and marks those farmers
 * dirty, so this migration only needs to re-save the dirty ones; it is
 * idempotent and works identically for the YAML and MySQL stores.
 */
public final class PayloadSchemaMigration implements DataMigrator {
    private final DataStore store;

    public PayloadSchemaMigration(DataStore store){this.store=Objects.requireNonNull(store);}

    @Override public int fromVersion(){return SchemaVersion.INITIAL;}
    @Override public int toVersion(){return SchemaVersion.CURRENT;}

    @Override public void migrate(){
        for(Farmer f:store.loadAll()){
            if(f.isDirty()){store.save(f);f.clearDirty();}
        }
    }
}
