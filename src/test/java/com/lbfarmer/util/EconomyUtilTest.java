package com.lbfarmer.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EconomyUtilTest {

    @Test
    void validAcceptsOnlyFiniteNonNegativeAmounts() {
        assertTrue(EconomyUtil.valid(0));
        assertTrue(EconomyUtil.valid(0.01));
        assertTrue(EconomyUtil.valid(1_000_000));
        assertFalse(EconomyUtil.valid(-0.01));
        assertFalse(EconomyUtil.valid(Double.NaN));
        assertFalse(EconomyUtil.valid(Double.POSITIVE_INFINITY));
        assertFalse(EconomyUtil.valid(Double.NEGATIVE_INFINITY));
    }

    @Test
    void formatUsesTwoDecimalsAndUsGrouping() {
        assertEquals("100.00", EconomyUtil.format(100));
        assertEquals("100.50", EconomyUtil.format(100.5));
        assertEquals("1,234.57", EconomyUtil.format(1234.567));
        assertEquals("0.00", EconomyUtil.format(0));
    }

    @Test
    void formatRejectsInvalidAmounts() {
        assertThrows(IllegalArgumentException.class, () -> EconomyUtil.format(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> EconomyUtil.format(-1));
    }

    @Test
    void afterTaxSubtractsRate() {
        assertEquals(90.0, EconomyUtil.afterTax(100, 0.10), 1e-9);
        assertEquals(100.0, EconomyUtil.afterTax(100, 0), 1e-9);
        assertEquals(0.0, EconomyUtil.afterTax(100, 1), 1e-9);
    }

    @Test
    void afterTaxRejectsInvalidInputs() {
        assertThrows(IllegalArgumentException.class, () -> EconomyUtil.afterTax(-5, 0.1));
        assertThrows(IllegalArgumentException.class, () -> EconomyUtil.afterTax(100, -0.1));
        assertThrows(IllegalArgumentException.class, () -> EconomyUtil.afterTax(100, 1.1));
        assertThrows(IllegalArgumentException.class, () -> EconomyUtil.afterTax(100, Double.NaN));
    }
}
