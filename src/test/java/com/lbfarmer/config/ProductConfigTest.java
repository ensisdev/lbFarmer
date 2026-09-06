package com.lbfarmer.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.StringReader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductConfigTest {
    private ProductConfig load() {
        String collected = """
                collected-materials:
                  CACTUS:
                    sellable: true
                    unit-price: 1.5
                    tax-price: 0.15
                    levels:
                      1: {price: 1000.0, unit-price: 1.6, capacity: 10000}
                      2: {price: 4500.0, capacity: 20000}
                  WHEAT: {unit-price: 2.5, levels: {}}
                  STICK: {unit-price: 0.01, model-data: 100, levels: {}}
                """;
        String defaults = """
                default-levels:
                  1: {price: 1000.0, capacity: 10000}
                  2: {price: 4500.0, capacity: 20000}
                """;
        return new ProductConfig(YamlConfiguration.loadConfiguration(new StringReader(collected)),
                YamlConfiguration.loadConfiguration(new StringReader(defaults)));
    }

    @Test
    void basePricesResolve() {
        ProductConfig config = load();
        assertEquals(2.5, config.unitPrice("wheat", 0, 0.0), 1e-9);
        assertEquals(1.5, config.unitPrice("cactus", 0, 0.0), 1e-9);
    }

    @Test
    void levelOverrideWinsOverBase() {
        ProductConfig config = load();
        assertEquals(1.6, config.unitPrice("cactus", 1, 0.0), 1e-9);
    }

    @Test
    void capacityFallsBackToDefaults() {
        ProductConfig config = load();
        assertEquals(10000, config.capacity("wheat", 1, 0));
        assertEquals(20000, config.capacity("cactus", 2, 0));
    }

    @Test
    void modelDataFilter() {
        ProductConfig config = load();
        assertEquals(100, config.modelData("stick"));
        assertEquals(-1, config.modelData("wheat"));
        assertTrue(config.sellable("cactus"));
        assertNotNull(config.product("CACTUS"));
    }
}
