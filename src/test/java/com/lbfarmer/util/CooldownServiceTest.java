package com.lbfarmer.util;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.StringReader;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CooldownServiceTest {
    private CooldownService service() {
        String yaml = """
                cooldowns:
                  move-cooldown: 180
                  sell-all-cooldown: 0
                  sell-xp-cooldown: 120
                  change-glowing-cooldown: 0
                  change-entity-cooldown: 0
                  change-profession-cooldown: 0
                  return-cooldown: 60
                """;
        return new CooldownService(YamlConfiguration.loadConfiguration(new StringReader(yaml)));
    }

    @Test
    void zeroCooldownAlwaysUsable() {
        CooldownService service = service();
        UUID player = UUID.randomUUID();
        assertTrue(service.tryUse(player, "sell-all"));
        assertTrue(service.tryUse(player, "sell-all"));
    }

    @Test
    void nonzeroCooldownBlocksSecondUse() {
        CooldownService service = service();
        UUID player = UUID.randomUUID();
        assertTrue(service.tryUse(player, "return"));
        assertFalse(service.tryUse(player, "return"));
        assertTrue(service.remaining(player, "return") > 0);
    }

    @Test
    void clearResetsCooldown() {
        CooldownService service = service();
        UUID player = UUID.randomUUID();
        assertTrue(service.tryUse(player, "return"));
        service.clear(player, "return");
        assertEquals(0, service.remaining(player, "return"));
        assertTrue(service.tryUse(player, "return"));
    }
}
