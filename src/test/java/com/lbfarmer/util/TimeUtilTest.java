package com.lbfarmer.util;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TimeUtilTest {

    @Test
    void toTicksConvertsMillisToServerTicks() {
        assertEquals(2, TimeUtil.toTicks(Duration.ofMillis(100)));
        assertEquals(20, TimeUtil.toTicks(Duration.ofSeconds(1)));
        assertEquals(0, TimeUtil.toTicks(Duration.ZERO));
        assertEquals(0, TimeUtil.toTicks(Duration.ofMillis(49)));
    }

    @Test
    void toTicksRejectsNegativeDuration() {
        assertThrows(IllegalArgumentException.class, () -> TimeUtil.toTicks(Duration.ofMillis(-1)));
    }

    @Test
    void formatRendersCompactDuration() {
        assertEquals("0s", TimeUtil.format(Duration.ofSeconds(0)));
        assertEquals("59s", TimeUtil.format(Duration.ofSeconds(59)));
        assertEquals("1m", TimeUtil.format(Duration.ofSeconds(60)));
        assertEquals("1m 1s", TimeUtil.format(Duration.ofSeconds(61)));
        assertEquals("1h", TimeUtil.format(Duration.ofSeconds(3600)));
        assertEquals("1h 1m 1s", TimeUtil.format(Duration.ofSeconds(3661)));
        assertEquals("1d", TimeUtil.format(Duration.ofSeconds(86400)));
        assertEquals("1d 1h 1m 1s", TimeUtil.format(Duration.ofSeconds(90061)));
    }

    @Test
    void formatClampsNegativeDurationToZero() {
        assertEquals("0s", TimeUtil.format(Duration.ofSeconds(-5)));
    }
}
