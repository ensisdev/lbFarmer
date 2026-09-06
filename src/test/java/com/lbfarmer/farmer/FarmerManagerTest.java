package com.lbfarmer.farmer;

import com.lbfarmer.testsupport.FakeDataStore;
import com.lbfarmer.testsupport.RecordingScheduler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.plugin.PluginMock;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FarmerManagerTest {
    private static final FarmerLevel LEVEL_1 = new FarmerLevel(1, 1000, 5000.0, "", 0.10);

    private ServerMock server;
    private PluginMock plugin;
    private FakeDataStore store;
    private RecordingScheduler scheduler;
    private FarmerManager manager;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.createMockPlugin();
        store = new FakeDataStore();
        scheduler = new RecordingScheduler();
        manager = new FarmerManager(plugin, store, scheduler);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private Farmer createFarmer(UUID owner) {
        return manager.createFarmer(owner, UUID.randomUUID(), "world", "", 0, 64, 0, LEVEL_1);
    }

    @Test
    void createFarmerCachesAndMarksDirty() {
        UUID owner = UUID.randomUUID();
        Farmer farmer = manager.createFarmer(owner, UUID.randomUUID(), "world", "region", 1, 2, 3, LEVEL_1);

        assertNotNull(farmer);
        assertEquals(owner, farmer.getOwnerId());
        assertTrue(farmer.isDirty());
        assertSame(farmer, manager.getFarmer(farmer.getId()));
        assertEquals(1, manager.snapshot().size());
    }

    @Test
    void createFarmerWithoutLocationIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> manager.createFarmer(UUID.randomUUID()));
    }

    @Test
    void getFarmerReturnsNullForUnknownOrNullId() {
        assertNull(manager.getFarmer(UUID.randomUUID()));
        assertNull(manager.getFarmer(null));
    }

    @Test
    void findByOwnerFiltersCache() {
        UUID owner = UUID.randomUUID();
        Farmer mine = createFarmer(owner);
        createFarmer(UUID.randomUUID());

        List<Farmer> found = manager.findByOwner(owner);
        assertEquals(1, found.size());
        assertSame(mine, found.get(0));
        assertEquals(List.of(), manager.findByOwner(UUID.randomUUID()));
        assertEquals(List.of(), manager.findByOwner(null));
    }

    @Test
    void removeDeletesFromCacheAndStore() {
        Farmer farmer = createFarmer(UUID.randomUUID());
        UUID id = farmer.getId();

        Farmer removed = manager.remove(id);
        assertSame(farmer, removed);
        assertNull(manager.getFarmer(id));
        assertEquals(List.of(id), store.deleted);

        assertNull(manager.remove(id));
        assertNull(manager.remove(null));
    }

    @Test
    void loadAllPopulatesCacheFromStore() {
        Farmer stored = new Farmer(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                "world", "", 0, 64, 0, LEVEL_1, true, Instant.now());
        store.farmers.put(stored.getId(), stored);

        manager.loadAll();
        assertSame(stored, manager.getFarmer(stored.getId()));
        assertEquals(1, manager.snapshot().size());
    }

    @Test
    void markDirtyOnlyAffectsKnownFarmers() {
        Farmer farmer = createFarmer(UUID.randomUUID());
        farmer.clearDirty();

        manager.markDirty(UUID.randomUUID());
        manager.markDirty(null);
        assertFalse(farmer.isDirty());

        manager.markDirty(farmer.getId());
        assertTrue(farmer.isDirty());
    }

    @Test
    void dirtySnapshotReturnsOnlyDirtyFarmers() {
        Farmer dirty = createFarmer(UUID.randomUUID());
        Farmer clean = createFarmer(UUID.randomUUID());
        clean.clearDirty();

        assertEquals(List.of(dirty), manager.dirtySnapshot());
    }

    @Test
    void startAutosaveSchedulesAsyncRepeatingTask() {
        manager.startAutosave(30);
        assertEquals(1, scheduler.calls.size());
        RecordingScheduler.Call call = scheduler.calls.get(0);
        assertEquals("runAsyncRepeating", call.kind());
        assertEquals(600, call.delayTicks());
        assertEquals(600, call.periodTicks());
    }

    @Test
    void startAutosaveClampsTinyIntervalsAndRejectsNegative() {
        manager.startAutosave(0);
        assertEquals(20, scheduler.calls.get(0).delayTicks());
        assertThrows(IllegalArgumentException.class, () -> manager.startAutosave(-1));
    }

    @Test
    void startAutosaveCancelsPreviousTask() {
        manager.startAutosave(30);
        RecordingScheduler.FakeTask first = scheduler.tasks.get(0);
        manager.startAutosave(60);
        assertTrue(first.cancelled());
        assertEquals(2, scheduler.calls.size());
    }

    @Test
    void saveDirtyPersistsOnlyDirtyFarmersAndClearsFlag() {
        Farmer dirty = createFarmer(UUID.randomUUID());
        Farmer clean = createFarmer(UUID.randomUUID());
        clean.clearDirty();

        manager.saveDirty();
        assertEquals(List.of(dirty.getId()), store.saved);
        assertFalse(dirty.isDirty());
    }

    @Test
    void saveDirtyRestoresFlagWhenStoreFails() {
        Farmer farmer = createFarmer(UUID.randomUUID());
        store.saveFailure = new RuntimeException("disk full");

        manager.saveDirty();
        assertTrue(farmer.isDirty());
        assertTrue(store.saved.isEmpty());
    }

    @Test
    void saveAllPersistsEveryFarmer() {
        Farmer first = createFarmer(UUID.randomUUID());
        Farmer second = createFarmer(UUID.randomUUID());
        second.clearDirty();

        manager.saveAll();
        assertEquals(2, store.saved.size());
        assertTrue(store.saved.contains(first.getId()));
        assertTrue(store.saved.contains(second.getId()));
    }

    @Test
    void flushBlockingWaitsUntilConcurrentSaveClearsDirtyFarmers() throws InterruptedException {
        createFarmer(UUID.randomUUID());
        store.saveDelayMillis = 80;

        Thread saver = new Thread(() -> {
            try {
                Thread.sleep(30);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
            manager.saveDirty();
        });
        saver.start();

        long start = System.nanoTime();
        manager.flushBlocking(2, TimeUnit.SECONDS);
        long elapsedMillis = (System.nanoTime() - start) / 1_000_000;
        saver.join(2000);

        assertTrue(elapsedMillis >= 100, "expected to block until the save finished, elapsed=" + elapsedMillis);
        assertEquals(1, store.saved.size());
    }

    @Test
    void flushBlockingTimesOutWhenFarmersStayDirty() {
        createFarmer(UUID.randomUUID());

        long start = System.nanoTime();
        manager.flushBlocking(100, TimeUnit.MILLISECONDS);
        long elapsedMillis = (System.nanoTime() - start) / 1_000_000;

        assertTrue(elapsedMillis >= 90, "expected to wait out the timeout, elapsed=" + elapsedMillis);
        assertEquals(0, store.saved.size());
    }

    @Test
    void flushBlockingReturnsImmediatelyWhenClean() {
        Farmer farmer = createFarmer(UUID.randomUUID());
        farmer.clearDirty();

        long start = System.nanoTime();
        manager.flushBlocking(2, TimeUnit.SECONDS);
        long elapsedMillis = (System.nanoTime() - start) / 1_000_000;

        assertTrue(elapsedMillis < 1000, "expected immediate return, elapsed=" + elapsedMillis);
    }
}
