package com.lbfarmer.storage;

import com.lbfarmer.config.LevelsConfig;
import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.farmer.FarmerLevel;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.StringReader;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SqliteDataStoreTest {
    private LevelsConfig levels() {
        return new LevelsConfig(YamlConfiguration.loadConfiguration(new StringReader("""
                levels:
                  '1': {capacity: 1000, upgrade-price: 5000.0, permission: '', tax-rate: 0.10}
                """)));
    }

    private Farmer farmer() {
        Farmer f = new Farmer(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                "world", "", 0, 64, 0, new FarmerLevel(1, 1000, 5000, "", 0.10), true, Instant.now());
        f.addStock("wheat", 50);
        return f;
    }

    @Test
    void roundTrip(@TempDir File dir) {
        SqliteDataStore store = new SqliteDataStore(new File(dir, "farmers.db"), levels());
        store.init();
        Farmer f = farmer();
        store.save(f);
        Farmer loaded = store.load(f.getId());
        assertEquals(50, loaded.amount("wheat"));
        assertEquals(f.getOwnerId(), loaded.getOwnerId());
        assertEquals(1, store.loadAll().size());
        store.delete(f.getId());
        assertNull(store.load(f.getId()));
        store.close();
    }
}
