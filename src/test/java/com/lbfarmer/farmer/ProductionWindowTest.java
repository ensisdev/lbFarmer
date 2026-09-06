package com.lbfarmer.farmer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductionWindowTest {
    private static final long MINUTE = 60_000L;
    private static final long BASE = 1_000_000L * MINUTE;

    private ProductionWindow window;

    @BeforeEach
    void setUp() {
        window = new ProductionWindow();
    }

    @Test
    void emptyWindowHasZeroRates() {
        assertTrue(window.isEmpty());
        assertEquals(0L, window.total());
        assertEquals(0.0, window.perMinute(BASE));
        assertEquals(0.0, window.perHour(BASE));
        assertEquals(0.0, window.perDay(BASE));
        assertEquals(-1L, window.anchorMinute());
    }

    @Test
    void recordAccumulatesWithinSameMinute() {
        window.record(5, BASE);
        window.record(7, BASE + 10_000L);
        assertEquals(12L, window.total());
        assertFalse(window.isEmpty());
        assertEquals(BASE / MINUTE, window.anchorMinute());
    }

    @Test
    void perMinuteUsesElapsedWindowOnly() {
        window.record(30, BASE);
        window.record(30, BASE + MINUTE);
        window.record(60, BASE + 2 * MINUTE);
        long now = BASE + 2 * MINUTE;
        assertEquals(120L, window.total());
        assertEquals(40.0, window.perMinute(now), 1e-9);
        assertEquals(2400.0, window.perHour(now), 1e-9);
        assertEquals(57600.0, window.perDay(now), 1e-9);
    }

    @Test
    void staleBucketsAreZeroedOnRollover() {
        window.record(100, BASE);
        long later = BASE + 5 * MINUTE;
        window.record(10, later);
        assertEquals(110L, window.total());
        long muchLater = BASE + 61 * MINUTE;
        window.record(1, muchLater);
        assertEquals(11L, window.total());
        assertEquals(11.0 / 60.0, window.perMinute(muchLater), 1e-9);
    }

    @Test
    void longGapClearsWholeRingExactlyOnce() {
        window.record(50, BASE);
        long farFuture = BASE + 500 * MINUTE;
        window.record(3, farFuture);
        assertEquals(3L, window.total());
        assertEquals(3.0 / 60.0, window.perMinute(farFuture), 1e-9);
    }

    @Test
    void elapsedMinutesClampedToSixty() {
        window.record(600, BASE);
        long now = BASE + 120 * MINUTE;
        assertEquals(600L, window.total());
        assertEquals(10.0, window.perMinute(now), 1e-9);
    }

    @Test
    void clockBackwardsBeforeAnchorIsIgnored() {
        window.record(10, BASE);
        window.record(99, BASE - 5 * MINUTE);
        assertEquals(10L, window.total());
    }

    @Test
    void nonPositiveAmountsAreIgnored() {
        window.record(0, BASE);
        window.record(-4, BASE);
        assertTrue(window.isEmpty());
        assertEquals(0L, window.total());
    }

    @Test
    void restoreRebuildsStateFromSnapshot() {
        window.record(11, BASE);
        window.record(22, BASE + MINUTE);
        long anchor = window.anchorMinute();
        long[] buckets = window.buckets();

        ProductionWindow restored = new ProductionWindow();
        restored.restore(anchor, buckets);
        long now = BASE + MINUTE;
        assertEquals(33L, restored.total());
        assertEquals(window.perMinute(now), restored.perMinute(now), 1e-9);
    }

    @Test
    void restoreWithInvalidAnchorResets() {
        window.record(10, BASE);
        window.restore(-1L, new long[]{99L});
        assertTrue(window.isEmpty());
        assertEquals(0L, window.total());
    }

    @Test
    void restoreClampsOversizedBucketArray() {
        long[] oversized = new long[ProductionWindow.MINUTES + 5];
        for (int i = 0; i < oversized.length; i++) oversized[i] = 1L;
        window.restore(BASE / MINUTE, oversized);
        assertEquals(ProductionWindow.MINUTES, window.total());
    }

    @Test
    void bucketsSnapshotIsDefensiveCopy() {
        window.record(4, BASE);
        long[] snapshot = window.buckets();
        snapshot[0] = 999L;
        assertEquals(4L, window.total());
    }
}
