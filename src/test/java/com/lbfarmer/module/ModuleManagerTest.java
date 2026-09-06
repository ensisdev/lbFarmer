package com.lbfarmer.module;

import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.farmer.FarmerLevel;
import com.lbfarmer.farmer.FarmerManager;
import com.lbfarmer.testsupport.FakeDataStore;
import com.lbfarmer.testsupport.RecordingScheduler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.plugin.PluginMock;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModuleManagerTest {
    private static final FarmerLevel LEVEL_1 = new FarmerLevel(1, 1000, 0, "", 0);

    private ServerMock server;
    private FarmerManager farmers;
    private ModuleManager modules;
    private Farmer farmer;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        PluginMock plugin = MockBukkit.createMockPlugin();
        farmers = new FarmerManager(plugin, new FakeDataStore(), new RecordingScheduler());
        modules = new ModuleManager();
        farmer = new Farmer(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                "world", "", 0, 64, 0, LEVEL_1, true, Instant.now());
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private FarmerModule fakeModule(String id, List<String> calls) {
        return new FarmerModule() {
            @Override
            public String getId() {
                return id;
            }

            @Override
            public String getDisplayName() {
                return id;
            }

            @Override
            public void enable(Farmer f) {
                calls.add("enable:" + id);
            }

            @Override
            public void disable(Farmer f) {
                calls.add("disable:" + id);
            }
        };
    }

    @Test
    void registerAndLookupModules() {
        FarmerModule module = fakeModule("hologram", new ArrayList<>());
        modules.register(module);
        modules.register(null);

        assertSame(module, modules.getModule("hologram"));
        assertNull(modules.getModule("unknown"));
        assertNull(modules.getModule(null));
        assertEquals(1, modules.allModules().size());
    }

    @Test
    void isEnabledMirrorsFarmerModuleFlags() {
        assertFalse(modules.isEnabled(farmer, "hologram"));
        farmer.restoreModule("hologram");
        assertTrue(modules.isEnabled(farmer, "hologram"));
        assertFalse(modules.isEnabled(null, "hologram"));
        assertFalse(modules.isEnabled(farmer, null));
    }

    @Test
    void setEnabledTogglesModuleAndMarksDirty() {
        List<String> calls = new ArrayList<>();
        FarmerModule module = fakeModule("hologram", calls);
        farmer.clearDirty();

        modules.setEnabled(farmers, farmer, module, true);
        assertTrue(farmer.hasModule("hologram"));
        assertTrue(farmer.isDirty());
        assertEquals(List.of("enable:hologram"), calls);

        farmer.clearDirty();
        modules.setEnabled(farmers, farmer, module, false);
        assertFalse(farmer.hasModule("hologram"));
        assertTrue(farmer.isDirty());
        assertEquals(List.of("enable:hologram", "disable:hologram"), calls);
    }

    @Test
    void setEnabledIgnoresNullArguments() {
        List<String> calls = new ArrayList<>();
        FarmerModule module = fakeModule("hologram", calls);

        modules.setEnabled(null, farmer, module, true);
        modules.setEnabled(farmers, null, module, true);
        modules.setEnabled(farmers, farmer, null, true);
        modules.setEnabled(farmers, farmer, module, false);

        assertFalse(farmer.hasModule("hologram"));
        assertTrue(calls.isEmpty());
    }

    @Test
    void applyLoadedEnablesPersistedModules() {
        List<String> calls = new ArrayList<>();
        modules.register(fakeModule("hologram", calls));
        modules.register(fakeModule("auto_sell", calls));
        farmer.restoreModule("hologram");
        farmer.restoreModule("auto_sell");

        modules.applyLoaded(farmer);
        assertEquals(java.util.Set.of("enable:hologram", "enable:auto_sell"), java.util.Set.copyOf(calls));
    }

    @Test
    void applyLoadedSwallowsModuleFailures() {
        List<String> calls = new ArrayList<>();
        FarmerModule broken = new FarmerModule() {
            @Override
            public String getId() {
                return "broken";
            }

            @Override
            public String getDisplayName() {
                return "broken";
            }

            @Override
            public void enable(Farmer f) {
                throw new IllegalStateException("boom");
            }

            @Override
            public void disable(Farmer f) {
            }
        };
        modules.register(broken);
        modules.register(fakeModule("hologram", calls));
        farmer.restoreModule("broken");
        farmer.restoreModule("hologram");

        modules.applyLoaded(farmer);
        assertEquals(List.of("enable:hologram"), calls);
    }

    @Test
    void applyLoadedIgnoresUnknownModulesAndNullFarmers() {
        farmer.restoreModule("unknown_module");
        farmer.clearDirty();
        modules.applyLoaded(farmer);
        modules.applyLoaded(null);
        assertFalse(farmer.isDirty());
    }
}
