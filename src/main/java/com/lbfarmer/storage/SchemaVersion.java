package com.lbfarmer.storage;

/**
 * Tracks the persistence schema version for migration purposes.
 */
public class SchemaVersion {

    /** The oldest schema version this build can still read. */
    public static final int INITIAL = 1;

    /** The current schema version shipped with this build. */
    public static final int CURRENT = 3;

    private int version;

    /**
     * @return the stored schema version.
     */
    public int getVersion() {
        return version;
    }
}
