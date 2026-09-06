package com.lbfarmer.npc;

import com.lbfarmer.config.AppearanceConfig;
import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.farmer.FarmerLevel;
import com.lbfarmer.farmer.FarmerManager;
import com.lbfarmer.hook.interaction.NoneInteractionHook;
import com.lbfarmer.hook.interaction.NpcSpec;
import com.lbfarmer.testsupport.FakeDataStore;
import com.lbfarmer.testsupport.RecordingScheduler;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.io.StringReader;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NpcServiceTest {
    private FarmerManager farmers;
    private NpcService npcs;

    @BeforeEach
    void setUp() {
        MockBukkit.mock();
        var plugin = MockBukkit.createMockPlugin();
        farmers = new FarmerManager(plugin, new FakeDataStore(), new RecordingScheduler());
        AppearanceConfig appearance = new AppearanceConfig(YamlConfiguration.loadConfiguration(new StringReader("""
                name: "&b&lFarmer"
                use-name: false
                default-type: VILLAGER
                default-baby: false
                default-villager-profession: FARMER
                default-glowing: false
                default-glowing-color: "BLUE"
                scale: 1.5
                """)));
        npcs = new NpcService(new RecordingScheduler(), farmers, appearance);
        npcs.setHook(new NoneInteractionHook());
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private Farmer farmer() {
        return new Farmer(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                "world", "", 0, 64, 0, new FarmerLevel(1, 1000, 5000, "", 0.10), true, Instant.now());
    }

    @Test
    void noneHookIsNeverAvailable() {
        assertFalse(npcs.available());
        Farmer f = farmer();
        npcs.create(f);
        npcs.update(f);
        npcs.remove(f);
        npcs.refreshAll(List.of(f));
        npcs.close();
    }

    @Test
    void specMapsFarmerAppearance() {
        Farmer f = farmer();
        f.setEntityType("iron_golem");
        f.setBaby(true);
        f.setProfession("librarian");
        f.setGlowing(true);
        f.setGlowColor("red");
        NpcSpec spec = npcs.specOf(f);
        assertEquals("IRON_GOLEM", spec.entityType());
        assertTrue(spec.baby());
        assertEquals("LIBRARIAN", spec.profession());
        assertTrue(spec.glowing());
        assertEquals("RED", spec.glowColor());
        assertEquals(1.5f, spec.scale());
    }
}
