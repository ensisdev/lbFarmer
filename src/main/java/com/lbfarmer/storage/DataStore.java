package com.lbfarmer.storage;

import com.lbfarmer.farmer.Farmer;

import java.util.Collection;
import java.util.UUID;

/**
 * Persistence abstraction for farmer data.
 *
 * <p>Implementations may be file-backed (YAML) or database-backed (MySQL).</p>
 */
public interface DataStore {

    /**
     * Initializes the store (open connections, create schema, etc.).
     */
    void init();

    /**
     * Loads a single farmer by id.
     *
     * @param id the farmer id.
     * @return the farmer, or {@code null} if absent.
     */
    Farmer load(UUID id);

    /**
     * Loads all persisted farmers.
     *
     * @return all stored farmers.
     */
    Collection<Farmer> loadAll();

    /**
     * Persists a single farmer.
     *
     * @param farmer the farmer to save.
     */
    void save(Farmer farmer);

    /**
     * Deletes a farmer by id.
     *
     * @param id the farmer id.
     */
    void delete(UUID id);

    /**
     * Closes the store and releases any held resources.
     */
    void close();
}
