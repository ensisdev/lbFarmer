package com.lbfarmer.storage;

import com.lbfarmer.config.LevelsConfig;
import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.farmer.FarmerRole;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.StringReader;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FarmerCodecTest {
    private static final String LEVELS_YAML = """
            levels:
              '1':
                capacity: 1000
                upgrade-price: 5000.0
                permission: ''
                tax-rate: 0.10
              '2':
                capacity: 5000
                upgrade-price: 15000.0
                permission: lbfarmer.level.2
                tax-rate: 0.08
            """;

    private FarmerCodec codec;

    @BeforeEach
    void setUp() {
        codec = new FarmerCodec(new LevelsConfig(YamlConfiguration.loadConfiguration(new StringReader(LEVELS_YAML))));
    }

    private Farmer newFarmer() {
        return new Farmer(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                "world_nether", "region-1", 1.5, 64, -2.5,
                codecLevels2(), false, Instant.ofEpochMilli(1_700_000_000_000L));
    }

    private com.lbfarmer.farmer.FarmerLevel codecLevels2() {
        return new com.lbfarmer.farmer.FarmerLevel(2, 5000, 15000.0, "lbfarmer.level.2", 0.08);
    }

    @Test
    void roundTripPreservesFarmerState() {
        Farmer original = newFarmer();
        original.addStock("wheat", 500);
        original.addStock("carrot", 7);
        UUID coop = UUID.randomUUID();
        original.restoreUser(coop, FarmerRole.COOP);
        original.restoreModule("hologram");
        original.setLastFullNotifiedAt(111L);
        original.clearDirty();

        Farmer restored = codec.deserialize(codec.serialize(original));

        assertEquals(original.getId(), restored.getId());
        assertEquals(original.getOwnerId(), restored.getOwnerId());
        assertEquals(original.getWorldId(), restored.getWorldId());
        assertEquals("world_nether", restored.getWorldName());
        assertEquals("region-1", restored.getRegionId());
        assertEquals(1.5, restored.getX());
        assertEquals(64, restored.getY());
        assertEquals(-2.5, restored.getZ());
        assertEquals(2, restored.getLevel().level());
        assertEquals(5000, restored.getLevel().capacity());
        assertFalse(restored.isCollecting());
        assertEquals(Instant.ofEpochMilli(1_700_000_000_000L), restored.getCreatedAt());
        assertEquals(500, restored.amount("wheat"));
        assertEquals(7, restored.amount("carrot"));
        assertEquals(FarmerRole.COOP, restored.roleOf(coop));
        assertTrue(restored.hasModule("hologram"));
        assertEquals(111L, restored.getLastFullNotifiedAt());
        assertFalse(restored.isDirty());
    }

    @Test
    void deserializeRejectsUnknownSchemaVersion() {
        String payload = """
                schema-version: 99
                id: %s
                owner: %s
                world:
                  id: %s
                  name: world
                level: 1
                """.formatted(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());
        assertThrows(IllegalStateException.class, () -> codec.deserialize(payload));
    }

    @Test
    void deserializeRejectsUnknownLevel() {
        String payload = """
                schema-version: %d
                id: %s
                owner: %s
                world:
                  id: %s
                  name: world
                level: 42
                """.formatted(SchemaVersion.CURRENT, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());
        assertThrows(IllegalArgumentException.class, () -> codec.deserialize(payload));
    }

    @Test
    void deserializeSkipsMalformedStockEntries() {
        String payload = """
                schema-version: %d
                id: %s
                owner: %s
                world:
                  id: %s
                  name: world
                level: 1
                stock:
                  wheat: 50
                  bad: -5
                """.formatted(SchemaVersion.CURRENT, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());

        Farmer farmer = codec.deserialize(payload);
        assertEquals(50, farmer.amount("wheat"));
        assertEquals(0, farmer.amount("bad"));
        assertEquals(50, farmer.totalAmount());
    }

    @Test
    void deserializeRejectsBlankPayload() {
        assertThrows(IllegalArgumentException.class, () -> codec.deserialize("   "));
        assertThrows(NullPointerException.class, () -> codec.deserialize(null));
    }

    @Test
    void serializeRejectsNull() {
        assertThrows(NullPointerException.class, () -> codec.serialize(null));
    }
}
