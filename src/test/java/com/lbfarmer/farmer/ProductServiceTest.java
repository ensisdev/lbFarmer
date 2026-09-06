package com.lbfarmer.farmer;

import com.lbfarmer.config.ProductConfig;
import com.lbfarmer.hook.economy.EconomyHook;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.StringReader;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductServiceTest {
    private ServerMock server;
    private PlayerMock player;
    private ProductService service;
    private FakeWallet economy;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        player = server.addPlayer("Upgrader");
        ProductConfig products = new ProductConfig(YamlConfiguration.loadConfiguration(new StringReader("""
                collected-materials:
                  CACTUS:
                    sellable: true
                    unit-price: 1.5
                    tax-price: 0.15
                    levels:
                      1: {price: 1000.0, unit-price: 1.6, capacity: 10000}
                      2: {price: 4500.0, capacity: 20000}
                  WHEAT: {unit-price: 2.5, levels: {}}
                """)), YamlConfiguration.loadConfiguration(new StringReader("""
                default-levels:
                  1: {price: 1000.0, capacity: 10000}
                """)));
        economy = new FakeWallet();
        service = new ProductService(products, economy);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private Farmer farmer() {
        return new Farmer(UUID.randomUUID(), player.getUniqueId(), UUID.randomUUID(),
                "world", "", 0, 64, 0, new FarmerLevel(1, 1000, 5000, "", 0.10), true, Instant.now());
    }

    @Test
    void upgradeChargesAndLevels() {
        Farmer farmer = farmer();
        ProductService.UpgradeResult result = service.upgrade(player, farmer, "cactus");
        assertTrue(result.ok());
        assertEquals(1, result.level());
        assertEquals(1, farmer.productLevel("cactus"));
        assertEquals(1000.0, economy.withdrawn, 1e-9);
    }

    @Test
    void unknownProductFails() {
        assertTrue(!service.upgrade(player, farmer(), "dirt").ok());
    }

    @Test
    void withdrawFailureKeepsLevel() {
        economy.failWithdraw = true;
        Farmer farmer = farmer();
        ProductService.UpgradeResult result = service.upgrade(player, farmer, "cactus");
        assertTrue(!result.ok());
        assertEquals(0, farmer.productLevel("cactus"));
    }

    static final class FakeWallet implements EconomyHook {
        double withdrawn;
        volatile boolean failWithdraw;

        @Override public boolean isAvailable() { return true; }
        @Override public double getBalance(UUID accountId) { return 0; }
        @Override public TransactionResult withdraw(UUID accountId, double amount) {
            if (failWithdraw) return TransactionResult.failure(amount, 0, "no funds");
            withdrawn += amount;
            return TransactionResult.success(amount, 0, null);
        }
        @Override public TransactionResult deposit(UUID accountId, double amount) {
            return TransactionResult.success(amount, amount, null);
        }
    }
}
