package com.lbfarmer.farmer;

import com.lbfarmer.config.ItemConfig;
import com.lbfarmer.config.MainConfig;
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
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SellServiceTest {
    private static final FarmerLevel LEVEL_TAXED = new FarmerLevel(1, 1000, 0, "", 0.10);
    private static final FarmerLevel LEVEL_FREE = new FarmerLevel(1, 1000, 0, "", 0.0);

    private ServerMock server;
    private ItemConfig items;
    private FakeEconomy economy;
    private SellService service;
    private PlayerMock seller;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        items = new ItemConfig(YamlConfiguration.loadConfiguration(new StringReader("""
                default-price: 0.0
                prices:
                  wheat: 2.0
                  carrot: 1.5
                """)));
        economy = new FakeEconomy();
        service = new SellService(items, economy, mainConfig(false, ""));
        seller = server.addPlayer("FarmerJoe");
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private MainConfig mainConfig(boolean taxEnabled, String taxAccount) {
        return new MainConfig(YamlConfiguration.loadConfiguration(new StringReader("""
                economy:
                  tax-enabled: %s
                  tax-account: %s
                """.formatted(taxEnabled, taxAccount))));
    }

    private Farmer farmer(FarmerLevel level) {
        return new Farmer(UUID.randomUUID(), seller.getUniqueId(), UUID.randomUUID(),
                "world", "", 0, 64, 0, level, true, Instant.now());
    }

    @Test
    void constructorRequiresEconomy() {
        assertThrows(NullPointerException.class,
                () -> new SellService(items, null, mainConfig(false, "")));
    }

    @Test
    void sellAllRejectsNullArguments() {
        assertEquals(Optional.empty(), service.sellAll(null, farmer(LEVEL_FREE)));
        assertEquals(Optional.empty(), service.sellAll(seller, null));
    }

    @Test
    void sellAllOnEmptyFarmerReturnsEmpty() {
        assertEquals(Optional.empty(), service.sellAll(seller, farmer(LEVEL_FREE)));
        assertTrue(economy.deposits.isEmpty());
    }

    @Test
    void sellAllCreditsNetAmountAndClearsStock() {
        Farmer farmer = farmer(LEVEL_TAXED);
        farmer.addStock("wheat", 100);

        Optional<SellService.Sale> sale = service.sellAll(seller, farmer);

        assertTrue(sale.isPresent());
        assertEquals(100, sale.get().amount());
        assertEquals(200.0, sale.get().gross(), 1e-9);
        assertEquals(20.0, sale.get().tax(), 1e-9);
        assertEquals(180.0, sale.get().net(), 1e-9);
        assertEquals(0, farmer.totalAmount());
        assertEquals(1, economy.deposits.size());
        assertEquals(seller.getUniqueId(), economy.deposits.get(0).accountId());
        assertEquals(180.0, economy.deposits.get(0).amount(), 1e-9);

        server.getPluginManager().assertEventFired(com.lbfarmer.api.event.FarmerSellEvent.class);
    }

    @Test
    void sellAllKeepsUnsellableItemsInStock() {
        Farmer farmer = farmer(LEVEL_FREE);
        farmer.addStock("wheat", 10);
        farmer.restoreStock("stone", 5L);

        Optional<SellService.Sale> sale = service.sellAll(seller, farmer);

        assertTrue(sale.isPresent());
        assertEquals(20.0, sale.get().gross(), 1e-9);
        assertEquals(0.0, sale.get().tax(), 1e-9);
        assertEquals(0, farmer.amount("wheat"));
        assertEquals(5, farmer.amount("stone"));
    }

    @Test
    void sellAllReturnsEmptyWhenNothingIsSellable() {
        Farmer farmer = farmer(LEVEL_FREE);
        farmer.restoreStock("stone", 5L);

        assertEquals(Optional.empty(), service.sellAll(seller, farmer));
        assertEquals(5, farmer.amount("stone"));
        assertTrue(economy.deposits.isEmpty());
    }

    @Test
    void sellAllPaysTaxToConfiguredAccount() {
        service = new SellService(items, economy, mainConfig(true, "ServerBank"));
        Farmer farmer = farmer(LEVEL_TAXED);
        farmer.addStock("wheat", 100);

        Optional<SellService.Sale> sale = service.sellAll(seller, farmer);

        assertTrue(sale.isPresent());
        assertEquals(2, economy.deposits.size());

        FakeEconomy.Deposit sellerDeposit = economy.deposits.stream()
                .filter(d -> d.accountId().equals(seller.getUniqueId()))
                .findFirst().orElseThrow();
        FakeEconomy.Deposit taxDeposit = economy.deposits.stream()
                .filter(d -> !d.accountId().equals(seller.getUniqueId()))
                .findFirst().orElseThrow();
        assertEquals(180.0, sellerDeposit.amount(), 1e-9);
        assertEquals(20.0, taxDeposit.amount(), 1e-9);
    }

    @Test
    void taxIsSkippedWhenAccountIsBlank() {
        service = new SellService(items, economy, mainConfig(true, "  "));
        Farmer farmer = farmer(LEVEL_TAXED);
        farmer.addStock("wheat", 100);

        service.sellAll(seller, farmer);
        assertEquals(1, economy.deposits.size());
    }

    @Test
    void failedDepositRestoresStock() {
        economy.failDeposits = true;
        Farmer farmer = farmer(LEVEL_TAXED);
        farmer.addStock("wheat", 100);

        assertEquals(Optional.empty(), service.sellAll(seller, farmer));
        assertEquals(100, farmer.amount("wheat"));
    }

    /** Records deposits and can be set to fail. */
    static final class FakeEconomy implements EconomyHook {
        record Deposit(UUID accountId, double amount) {
        }

        final List<Deposit> deposits = new ArrayList<>();
        volatile boolean failDeposits;

        @Override
        public boolean isAvailable() {
            return true;
        }

        @Override
        public double getBalance(UUID accountId) {
            return 0;
        }

        @Override
        public TransactionResult withdraw(UUID accountId, double amount) {
            return TransactionResult.success(amount, 0, null);
        }

        @Override
        public TransactionResult deposit(UUID accountId, double amount) {
            if (failDeposits) {
                return TransactionResult.failure(amount, 0, "economy unavailable");
            }
            deposits.add(new Deposit(accountId, amount));
            return TransactionResult.success(amount, amount, null);
        }
    }
}
