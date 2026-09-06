package com.lbfarmer.farmer;

import com.lbfarmer.config.MainConfig;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.StringReader;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FarmerExtensionTest {
    private Farmer farmer() {
        return new Farmer(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                "world", "", 0, 64, 0, new FarmerLevel(1, 1000, 5000, "", 0.10), true, Instant.now());
    }

    @Test
    void xpAccumulatesAndDrains() {
        Farmer farmer = farmer();
        farmer.addStoredXp(100);
        assertEquals(100, farmer.getStoredXp(), 1e-9);
        assertEquals(40, farmer.takeStoredXp(40), 1e-9);
        assertEquals(60, farmer.getStoredXp(), 1e-9);
        assertEquals(60, farmer.takeStoredXp(500), 1e-9);
        assertEquals(0, farmer.getStoredXp(), 1e-9);
    }

    @Test
    void appearanceMutations() {
        Farmer farmer = farmer();
        farmer.setEntityType("iron_golem");
        farmer.setBaby(true);
        farmer.setProfession("librarian");
        farmer.setGlowing(true);
        farmer.setGlowColor("red");
        assertEquals("IRON_GOLEM", farmer.getEntityType());
        assertTrue(farmer.isBaby());
        assertEquals("LIBRARIAN", farmer.getProfession());
        assertTrue(farmer.isGlowing());
        assertEquals("RED", farmer.getGlowColor());
    }

    @Test
    void productLevels() {
        Farmer farmer = farmer();
        assertEquals(0, farmer.productLevel("cactus"));
        farmer.setProductLevel("cactus", 3);
        assertEquals(3, farmer.productLevel("CACTUS"));
        farmer.setProductLevel("cactus", 0);
        assertEquals(0, farmer.productLevel("cactus"));
    }

    @Test
    void logCleanerPrunesOldestFirst() {
        MainConfig config = new MainConfig(YamlConfiguration.loadConfiguration(new StringReader(
                "log-cleaner:\n  enabled: true\n  clean-old-logs-after: 4\n  logs-to-clean: 2\n")));
        LogService service = new LogService(config);
        Farmer farmer = farmer();
        for (int i = 0; i < 5; i++)
            service.log(farmer, FarmerLog.now(null, FarmerLog.LogType.SALE, "sale " + i));
        assertEquals(2, farmer.getLogs().size());
        assertEquals("sale 4", farmer.getLogs().get(farmer.getLogs().size() - 1).detail());
        assertFalse(service.recent(farmer, 2).isEmpty());
    }

    @Test
    void rankPermissionsToggle() {
        Farmer farmer = farmer();
        farmer.setRankPermission("member", "SELL", true);
        assertTrue(farmer.getRankPermissions().get("member").contains("SELL"));
        farmer.setRankPermission("member", "SELL", false);
        assertFalse(farmer.getRankPermissions().getOrDefault("member", java.util.Set.of()).contains("SELL"));
    }
}
