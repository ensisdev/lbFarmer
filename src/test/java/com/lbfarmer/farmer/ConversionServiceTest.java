package com.lbfarmer.farmer;

import com.lbfarmer.config.ConversionConfig;
import com.lbfarmer.util.CooldownService;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.StringReader;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConversionServiceTest {
    private ServerMock server;
    private PlayerMock player;
    private ConversionService service;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        player = server.addPlayer("Crafter");
        ConversionConfig conversions = new ConversionConfig(YamlConfiguration.loadConfiguration(new StringReader("""
                gold-nugget-to-ingot:
                  item: {material: GOLD_INGOT}
                  slot: 0
                  conversion-type: BOTH
                  requirements:
                    price: 0.0
                    products: [9:GOLD_NUGGET]
                  converts-to:
                    products: [1:GOLD_INGOT]
                    messages: []
                    money: 0.0
                  cooldown: 0
                """)));
        CooldownService cooldowns = new CooldownService(YamlConfiguration.loadConfiguration(new StringReader("""
                cooldowns: {}
                """)));
        service = new ConversionService(conversions, new ProductServiceTest.FakeWallet(), cooldowns);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private Farmer farmer() {
        Farmer f = new Farmer(UUID.randomUUID(), player.getUniqueId(), UUID.randomUUID(),
                "world", "", 0, 64, 0, new FarmerLevel(1, 100000, 5000, "", 0.0), true, Instant.now());
        f.restoreStock("gold_nugget", 18L);
        return f;
    }

    @Test
    void bulkConvertsAllInputs() {
        Farmer farmer = farmer();
        ConversionService.Result result = service.convert(player, farmer, "gold-nugget-to-ingot", true);
        assertTrue(result.ok());
        assertEquals(0, farmer.amount("gold_nugget"));
        assertEquals(2, farmer.amount("gold_ingot"));
    }

    @Test
    void missingInputsFail() {
        Farmer farmer = farmer();
        farmer.removeStock("gold_nugget", 18);
        ConversionService.Result result = service.convert(player, farmer, "gold-nugget-to-ingot", false);
        assertTrue(!result.ok());
    }

    @Test
    void unknownConversionFails() {
        ConversionService.Result result = service.convert(player, farmer(), "nope", false);
        assertTrue(!result.ok());
    }
}
