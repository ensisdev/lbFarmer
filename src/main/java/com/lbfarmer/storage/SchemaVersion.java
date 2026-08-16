package com.lbfarmer.storage;

/**
 * Tracks the persistence schema version for migration purposes.
 */
public class SchemaVersion {

    /** The current schema version shipped with this build. */
    public static final int CURRENT = 1;

    private int version;

    /**
     * @return the stored schema version.
     */
    public int getVersion() {
        return version;
    }
}
