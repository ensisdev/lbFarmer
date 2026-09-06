package com.lbfarmer.farmer;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FarmerLevelTest {

    @Test
    void validLevelIsAccepted() {
        assertDoesNotThrow(() -> new FarmerLevel(1, 1000, 5000.0, "", 0.10));
        assertDoesNotThrow(() -> new FarmerLevel(2, 5000, 0.0, "lbfarmer.level.2", 0.0));
    }

    @Test
    void levelMustBePositive() {
        assertThrows(IllegalArgumentException.class, () -> new FarmerLevel(0, 1000, 0, "", 0));
        assertThrows(IllegalArgumentException.class, () -> new FarmerLevel(-1, 1000, 0, "", 0));
    }

    @Test
    void capacityMustBeNonNegative() {
        assertThrows(IllegalArgumentException.class, () -> new FarmerLevel(1, -1, 0, "", 0));
    }

    @Test
    void upgradePriceMustBeNonNegative() {
        assertThrows(IllegalArgumentException.class, () -> new FarmerLevel(1, 1000, -0.01, "", 0));
    }

    @Test
    void taxRateMustBeWithinZeroAndOne() {
        assertThrows(IllegalArgumentException.class, () -> new FarmerLevel(1, 1000, 0, "", -0.01));
        assertThrows(IllegalArgumentException.class, () -> new FarmerLevel(1, 1000, 0, "", 1.01));
        assertThrows(IllegalArgumentException.class, () -> new FarmerLevel(1, 1000, 0, "", Double.NaN));
        assertDoesNotThrow(() -> new FarmerLevel(1, 1000, 0, "", 0.99));
        assertDoesNotThrow(() -> new FarmerLevel(1, 1000, 0, "", 1.0));
    }

    @Test
    void upgradePriceMustBeFinite() {
        assertThrows(IllegalArgumentException.class, () -> new FarmerLevel(1, 1000, Double.NaN, "", 0));
        assertThrows(IllegalArgumentException.class, () -> new FarmerLevel(1, 1000, Double.POSITIVE_INFINITY, "", 0));
    }

    @Test
    void roleHierarchyIncludesLowerRoles() {
        assertTrue(FarmerRole.OWNER.includes(FarmerRole.OWNER));
        assertTrue(FarmerRole.OWNER.includes(FarmerRole.MEMBER));
        assertTrue(FarmerRole.OWNER.includes(FarmerRole.COOP));
        assertTrue(FarmerRole.MEMBER.includes(FarmerRole.COOP));
        assertFalse(FarmerRole.COOP.includes(FarmerRole.MEMBER));
        assertFalse(FarmerRole.MEMBER.includes(FarmerRole.OWNER));
        assertFalse(FarmerRole.OWNER.includes(null));
    }
}
