package com.lbfarmer.hook.placeholder;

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
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LbFarmerExpansionTest {
    private ServerMock server;
    private FarmerManager farmers;
    private LbFarmerExpansion expansion;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        var plugin = MockBukkit.createMockPlugin();
        farmers = new FarmerManager(plugin, new FakeDataStore(), new RecordingScheduler());
        expansion = new LbFarmerExpansion(farmers);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void tagsResolve() {
        PlayerMock player = server.addPlayer("Econ");
        Farmer f = farmers.createFarmer(player.getUniqueId(), UUID.randomUUID(), "world", "", 0, 64, 0,
                new FarmerLevel(1, 1000, 5000, "", 0.10));
        f.addStock("wheat", 100);
        f.addStoredXp(25);

        assertEquals("100", expansion.onRequest(player, "stored"));
        assertEquals("1", expansion.onRequest(player, "level"));
        assertEquals("10", expansion.onRequest(player, "fullness"));
        assertEquals("25", expansion.onRequest(player, "xp"));
        assertEquals("1", expansion.onRequest(player, "farmers"));
        assertEquals("Econ", expansion.onRequest(player, "top_earned_1"));
        assertEquals("-", expansion.onRequest(player, "top_earned_5"));
        assertEquals("", expansion.onRequest(player, "bogus"));
    }
}
