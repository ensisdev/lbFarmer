package com.lbfarmer.testsupport;

import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.storage.DataStore;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** In-memory {@link DataStore} for tests. */
public final class FakeDataStore implements DataStore {
    public final Map<UUID, Farmer> farmers = new ConcurrentHashMap<>();
    public final List<UUID> deleted = new ArrayList<>();
    public final List<UUID> saved = new ArrayList<>();
    public volatile RuntimeException saveFailure;
    public volatile long saveDelayMillis;
    public boolean initialized;
    public boolean closed;

    @Override
    public void init() {
        initialized = true;
    }

    @Override
    public Farmer load(UUID id) {
        return farmers.get(id);
    }

    @Override
    public Collection<Farmer> loadAll() {
        return List.copyOf(farmers.values());
    }

    @Override
    public void save(Farmer farmer) {
        if (saveDelayMillis > 0) {
            try {
                Thread.sleep(saveDelayMillis);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        if (saveFailure != null) {
            throw saveFailure;
        }
        synchronized (saved) {
            saved.add(farmer.getId());
        }
        farmers.put(farmer.getId(), farmer);
    }

    @Override
    public void delete(UUID id) {
        deleted.add(id);
        farmers.remove(id);
    }

    @Override
    public void close() {
        closed = true;
    }
}
