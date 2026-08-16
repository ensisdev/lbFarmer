package com.lbfarmer.storage.migration;

/**
 * Performs a single-step migration of persisted data between schema versions.
 */
public interface DataMigrator {

    /**
     * @return the schema version this migrator upgrades from.
     */
    int fromVersion();

    /**
     * @return the schema version this migrator upgrades to.
     */
    int toVersion();

    /**
     * Executes the migration.
     */
    void migrate();
}
