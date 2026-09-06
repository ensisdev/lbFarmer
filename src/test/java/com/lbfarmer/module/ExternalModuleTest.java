package com.lbfarmer.module;

import com.lbfarmer.api.module.LbFarmerModule;
import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.farmer.FarmerLevel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExternalModuleTest {
    static final class StubModule implements LbFarmerModule {
        final AtomicBoolean loaded = new AtomicBoolean();
        final AtomicBoolean unloaded = new AtomicBoolean();
        final AtomicBoolean ticked = new AtomicBoolean();

        @Override public String getId() { return "stub"; }
        @Override public String getDisplayName() { return "Stub"; }
        @Override public void onLoad() { loaded.set(true); }
        @Override public void onUnload() { unloaded.set(true); }
        @Override public void tick(Farmer farmer) { ticked.set(true); }
    }

    private Farmer farmer() {
        return new Farmer(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                "world", "", 0, 64, 0, new FarmerLevel(1, 1000, 5000, "", 0.10), true, Instant.now());
    }

    @Test
    void adapterDelegatesLifecycle() {
        StubModule stub = new StubModule();
        ExternalModuleAdapter adapter = new ExternalModuleAdapter(stub);
        assertEquals("stub", adapter.getId());
        assertEquals("Stub", adapter.getDisplayName());
        Farmer farmer = farmer();
        adapter.enable(farmer);
        adapter.tick(farmer, null);
        adapter.disable(farmer);
        assertTrue(stub.ticked.get());
    }

    @Test
    void loaderHandlesEmptyDir(@TempDir File dir) {
        ExternalModuleLoader loader = new ExternalModuleLoader(new File(dir, "modules"),
                Logger.getLogger("test"));
        assertTrue(loader.loadAll().isEmpty());
        loader.close();
    }

    @Test
    void moduleAttributesRoundTrip() {
        Farmer farmer = farmer();
        farmer.setModuleAttribute("stub", "mode", "fast");
        assertEquals("fast", farmer.getModuleAttribute("STUB", "mode"));
        farmer.setModuleAttribute("stub", "mode", null);
        assertEquals(null, farmer.getModuleAttribute("stub", "mode"));
    }
}
