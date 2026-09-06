package com.lbfarmer.gui.framework;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClickGuardTest {

    private ClickGuard guard() {
        return new ClickGuard(Duration.ofMillis(250), Duration.ofSeconds(5));
    }

    @Test
    void constructorRejectsNonPositiveDurations() {
        assertThrows(IllegalArgumentException.class,
                () -> new ClickGuard(Duration.ZERO, Duration.ofSeconds(5)));
        assertThrows(IllegalArgumentException.class,
                () -> new ClickGuard(Duration.ofMillis(100), Duration.ZERO));
        assertThrows(IllegalArgumentException.class,
                () -> new ClickGuard(Duration.ofMillis(-1), Duration.ofSeconds(5)));
    }

    @Test
    void allowBlocksRapidRepeatedClicks() {
        ClickGuard guard = guard();
        UUID player = UUID.randomUUID();

        assertTrue(guard.allow(player, "buy"));
        assertFalse(guard.allow(player, "buy"));
    }

    @Test
    void allowTracksPlayerAndActionIndependently() {
        ClickGuard guard = guard();
        UUID alice = UUID.randomUUID();
        UUID bob = UUID.randomUUID();

        assertTrue(guard.allow(alice, "buy"));
        assertTrue(guard.allow(bob, "buy"));
        assertTrue(guard.allow(alice, "sell"));
        assertFalse(guard.allow(alice, "buy"));
    }

    @Test
    void allowNormalizesActionCaseAndWhitespace() {
        ClickGuard guard = guard();
        UUID player = UUID.randomUUID();

        assertTrue(guard.allow(player, " BUY "));
        assertFalse(guard.allow(player, "buy"));
    }

    @Test
    void allowRejectsBlankAction() {
        ClickGuard guard = guard();
        UUID player = UUID.randomUUID();
        assertThrows(IllegalArgumentException.class, () -> guard.allow(player, "   "));
        assertThrows(NullPointerException.class, () -> guard.allow(null, "buy"));
    }

    @Test
    void allowSucceedsAfterCooldownExpires() throws InterruptedException {
        ClickGuard guard = new ClickGuard(Duration.ofMillis(1), Duration.ofSeconds(5));
        UUID player = UUID.randomUUID();

        assertTrue(guard.allow(player, "buy"));
        Thread.sleep(15);
        assertTrue(guard.allow(player, "buy"));
    }

    @Test
    void customCooldownOverridesDefault() throws InterruptedException {
        ClickGuard guard = guard();
        UUID player = UUID.randomUUID();

        assertTrue(guard.allow(player, "buy", Duration.ofMillis(1)));
        Thread.sleep(15);
        assertTrue(guard.allow(player, "buy", Duration.ofMillis(1)));
    }

    @Test
    void acquireAndReleaseManageExclusiveLock() {
        ClickGuard guard = guard();
        UUID player = UUID.randomUUID();

        assertTrue(guard.acquire(player, "upgrade"));
        assertFalse(guard.acquire(player, "upgrade"));
        assertTrue(guard.isLocked(player, "upgrade"));
        assertTrue(guard.acquire(player, "other"));

        guard.release(player, "upgrade");
        assertFalse(guard.isLocked(player, "upgrade"));
        assertTrue(guard.acquire(player, "upgrade"));
    }

    @Test
    void lockExpiresAfterTimeout() throws InterruptedException {
        ClickGuard guard = new ClickGuard(Duration.ofMillis(250), Duration.ofMillis(1));
        UUID player = UUID.randomUUID();

        assertTrue(guard.acquire(player, "upgrade"));
        Thread.sleep(15);
        assertFalse(guard.isLocked(player, "upgrade"));
        assertTrue(guard.acquire(player, "upgrade"));
    }

    @Test
    void cleanupRemovesAllEntriesForPlayer() throws InterruptedException {
        ClickGuard guard = new ClickGuard(Duration.ofMillis(1), Duration.ofMillis(1));
        UUID player = UUID.randomUUID();

        guard.allow(player, "buy");
        guard.acquire(player, "upgrade");
        Thread.sleep(15);

        guard.cleanup(player);
        assertTrue(guard.allow(player, "buy"));
        assertTrue(guard.acquire(player, "upgrade"));
    }

    @Test
    void cleanupCooldownsKeepsLocks() {
        ClickGuard guard = guard();
        UUID player = UUID.randomUUID();

        guard.allow(player, "buy");
        guard.acquire(player, "upgrade");

        guard.cleanupCooldowns(player);
        assertTrue(guard.allow(player, "buy"));
        assertFalse(guard.acquire(player, "upgrade"));
    }

    @Test
    void closeClearsAllState() {
        ClickGuard guard = guard();
        UUID player = UUID.randomUUID();

        guard.allow(player, "buy");
        guard.acquire(player, "upgrade");
        guard.close();

        assertTrue(guard.allow(player, "buy"));
        assertTrue(guard.acquire(player, "upgrade"));
    }
}
