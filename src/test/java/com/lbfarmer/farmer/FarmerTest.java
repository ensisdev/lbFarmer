package com.lbfarmer.farmer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FarmerTest {
    private static final FarmerLevel LEVEL_1 = new FarmerLevel(1, 1000, 5000.0, "", 0.10);
    private static final FarmerLevel LEVEL_2 = new FarmerLevel(2, 5000, 15000.0, "lbfarmer.level.2", 0.08);

    private UUID ownerId;
    private UUID worldId;
    private Farmer farmer;

    @BeforeEach
    void setUp() {
        ownerId = UUID.randomUUID();
        worldId = UUID.randomUUID();
        farmer = new Farmer(UUID.randomUUID(), ownerId, worldId, "world", "", 0, 64, 0, LEVEL_1, true, Instant.now());
    }

    @Test
    void constructorExposesIdentityAndLocation() {
        assertEquals(ownerId, farmer.getOwnerId());
        assertEquals(worldId, farmer.getWorldId());
        assertEquals("world", farmer.getWorldName());
        assertEquals("", farmer.getRegionId());
        assertEquals(0, farmer.getX());
        assertEquals(64, farmer.getY());
        assertEquals(0, farmer.getZ());
        assertSame(LEVEL_1, farmer.getLevel());
        assertTrue(farmer.isCollecting());
        assertTrue(farmer.getCreatedAt().toEpochMilli() > 0);
        assertTrue(farmer.isDirty());
    }

    @Test
    void constructorNormalizesNullOptionals() {
        Farmer lenient = new Farmer(UUID.randomUUID(), ownerId, worldId, null, null, 0, 0, 0, LEVEL_1, true, null);
        assertEquals("", lenient.getWorldName());
        assertEquals("", lenient.getRegionId());
        assertTrue(lenient.getCreatedAt().toEpochMilli() > 0);
    }

    @Test
    void constructorRejectsNullRequiredArguments() {
        assertThrows(NullPointerException.class, () ->
                new Farmer(null, ownerId, worldId, "world", "", 0, 0, 0, LEVEL_1, true, Instant.now()));
        assertThrows(NullPointerException.class, () ->
                new Farmer(UUID.randomUUID(), null, worldId, "world", "", 0, 0, 0, LEVEL_1, true, Instant.now()));
        assertThrows(NullPointerException.class, () ->
                new Farmer(UUID.randomUUID(), ownerId, null, "world", "", 0, 0, 0, LEVEL_1, true, Instant.now()));
        assertThrows(NullPointerException.class, () ->
                new Farmer(UUID.randomUUID(), ownerId, worldId, "world", "", 0, 0, 0, null, true, Instant.now()));
    }

    @Test
    void addStockRespectsLevelCapacity() {
        assertEquals(100, farmer.addStock("wheat", 100));
        assertEquals(100, farmer.amount("wheat"));

        assertEquals(900, farmer.addStock("carrot", 950));
        assertEquals(900, farmer.amount("carrot"));
        assertEquals(1000, farmer.totalAmount());

        assertEquals(0, farmer.addStock("potato", 10));
        assertEquals(0, farmer.amount("potato"));
    }

    @Test
    void addStockRejectsNegativeAmounts() {
        assertThrows(IllegalArgumentException.class, () -> farmer.addStock("wheat", -1));
        assertEquals(0, farmer.addStock("wheat", 0));
        assertEquals(0, farmer.totalAmount());
    }

    @Test
    void removeStockClampsToAvailableAmountAndCleansKeys() {
        farmer.addStock("wheat", 100);
        assertEquals(40, farmer.removeStock("wheat", 40));
        assertEquals(60, farmer.amount("wheat"));

        assertEquals(60, farmer.removeStock("wheat", 999));
        assertFalse(farmer.getStock().containsKey("wheat"));
        assertEquals(0, farmer.removeStock("wheat", 10));
        assertThrows(IllegalArgumentException.class, () -> farmer.removeStock("wheat", -1));
    }

    @Test
    void takeStockRemovesExactlyTheRequestedSnapshot() {
        farmer.addStock("wheat", 100);
        farmer.addStock("carrot", 50);
        farmer.clearDirty();

        Map<String, Long> removed = farmer.takeStock(Map.of("wheat", 60L, "carrot", 999L, "potato", 5L));
        assertEquals(Map.of("wheat", 60L, "carrot", 50L), removed);
        assertEquals(40, farmer.amount("wheat"));
        assertEquals(0, farmer.amount("carrot"));
        assertTrue(farmer.isDirty());
    }

    @Test
    void restoreStockMergesWithoutCapacityLimit() {
        farmer.addStock("wheat", 900);
        java.util.HashMap<String, Long> restored = new java.util.HashMap<>();
        restored.put("wheat", 200L);
        restored.put("carrot", 50L);
        restored.put("potato", -5L);
        restored.put("null_key", null);
        farmer.restoreStock(restored);
        assertEquals(1100, farmer.amount("wheat"));
        assertEquals(50, farmer.amount("carrot"));
        assertEquals(0, farmer.amount("potato"));
    }

    @Test
    void restoreStockSingleKeyReplacesValue() {
        farmer.addStock("wheat", 900);
        farmer.restoreStock("wheat", 200);
        assertEquals(200, farmer.amount("wheat"));

        farmer.restoreStock("wheat", -1);
        assertEquals(200, farmer.amount("wheat"));
    }

    @Test
    void totalAmountSaturatesInsteadOfOverflowing() {
        farmer.restoreStock("a", Long.MAX_VALUE - 5);
        farmer.restoreStock("b", 100L);
        assertEquals(Long.MAX_VALUE, farmer.totalAmount());
    }

    @Test
    void setLevelUpdatesLevelAndMarksDirty() {
        farmer.clearDirty();
        farmer.setLevel(LEVEL_2);
        assertSame(LEVEL_2, farmer.getLevel());
        assertEquals(5000, farmer.getLevel().capacity());
        assertTrue(farmer.isDirty());
    }

    @Test
    void setCollectingOnlyMarksDirtyOnChange() {
        farmer.clearDirty();
        farmer.setCollecting(true);
        assertFalse(farmer.isDirty());

        farmer.setCollecting(false);
        assertFalse(farmer.isCollecting());
        assertTrue(farmer.isDirty());
    }

    @Test
    void fullnessPercentReflectsStockRatio() {
        assertEquals(0.0, farmer.fullnessPercent(), 1e-9);
        farmer.addStock("wheat", 250);
        assertEquals(25.0, farmer.fullnessPercent(), 1e-9);
        farmer.addStock("wheat", 750);
        assertEquals(100.0, farmer.fullnessPercent(), 1e-9);
    }

    @Test
    void stockSnapshotIsImmutableDefensiveCopy() {
        farmer.addStock("wheat", 10);
        Map<String, Long> snapshot = farmer.getStock();
        assertEquals(10, snapshot.get("wheat"));
        assertThrows(UnsupportedOperationException.class, () -> snapshot.put("wheat", 999L));
        assertEquals(10, farmer.amount("wheat"));
    }

    @Test
    void userManagementTracksRoles() {
        UUID member = UUID.randomUUID();
        UUID coop = UUID.randomUUID();
        UUID stranger = UUID.randomUUID();

        farmer.setUser(member, FarmerRole.MEMBER);
        farmer.restoreUser(coop, FarmerRole.COOP);

        assertEquals(FarmerRole.OWNER, farmer.roleOf(ownerId));
        assertEquals(FarmerRole.MEMBER, farmer.roleOf(member));
        assertEquals(FarmerRole.COOP, farmer.roleOf(coop));
        assertNull(farmer.roleOf(stranger));
        assertEquals(2, farmer.getUsers().size());
        assertFalse(farmer.getUsers().containsKey(ownerId));

        farmer.removeUser(member);
        assertNull(farmer.roleOf(member));
    }

    @Test
    void ownerRoleIsImmutable() {
        assertThrows(IllegalArgumentException.class, () -> farmer.setUser(ownerId, FarmerRole.MEMBER));
        assertThrows(IllegalArgumentException.class, () -> farmer.removeUser(ownerId));
        assertThrows(NullPointerException.class, () -> farmer.setUser(UUID.randomUUID(), null));
    }

    @Test
    void moduleTogglesAreTracked() {
        assertFalse(farmer.hasModule("auto_sell"));

        farmer.setModule("auto_sell", true);
        assertTrue(farmer.hasModule("auto_sell"));
        assertEquals(Set.of("auto_sell"), farmer.getEnabledModules());

        farmer.restoreModule("hologram");
        assertEquals(Set.of("auto_sell", "hologram"), farmer.getEnabledModules());

        farmer.setModule("auto_sell", false);
        assertFalse(farmer.hasModule("auto_sell"));
        assertEquals(Set.of("hologram"), farmer.getEnabledModules());
    }

    @Test
    void dirtyFlagLifecycle() {
        assertTrue(farmer.isDirty());
        assertTrue(farmer.clearDirty());
        assertFalse(farmer.isDirty());
        assertFalse(farmer.clearDirty());

        farmer.addStock("wheat", 1);
        assertTrue(farmer.isDirty());
        assertTrue(farmer.clearDirty());
        assertFalse(farmer.isDirty());

        farmer.markDirty();
        assertTrue(farmer.isDirty());
    }

    @Test
    void fullNotificationTimestampIsMutable() {
        farmer.setLastFullNotifiedAt(456L);
        assertEquals(456L, farmer.getLastFullNotifiedAt());
    }

    @Test
    void concurrentAddStockIsThreadSafe() throws InterruptedException {
        FarmerLevel big = new FarmerLevel(1, 100_000, 0, "", 0);
        Farmer target = new Farmer(UUID.randomUUID(), ownerId, worldId, "world", "", 0, 64, 0, big, true, Instant.now());

        int threads = 4;
        int addsPerThread = 1000;
        CountDownLatch start = new CountDownLatch(1);
        List<Thread> workers = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            workers.add(new Thread(() -> {
                try {
                    start.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
                for (int j = 0; j < addsPerThread; j++) {
                    target.addStock("wheat", 1);
                }
            }));
        }
        workers.forEach(Thread::start);
        start.countDown();
        for (Thread worker : workers) {
            worker.join(5000);
        }

        assertEquals((long) threads * addsPerThread, target.amount("wheat"));
    }
}
