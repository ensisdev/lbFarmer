package com.lbfarmer.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.StringReader;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemConfigTest {

    private ItemConfig load(String yaml) {
        return new ItemConfig(YamlConfiguration.loadConfiguration(new StringReader(yaml)));
    }

    @Test
    void priceLookupIsCaseInsensitiveAndNormalized() {
        ItemConfig config = load("""
                default-price: 1.0
                prices:
                  wheat: 2.0
                  DIAMOND: 100.0
                """);
        assertEquals(2.0, config.price("wheat"));
        assertEquals(2.0, config.price("  WHEAT "));
        assertEquals(100.0, config.price("diamond"));
        assertEquals(1.0, config.price("stone"));
    }

    @Test
    void sellableRequiresPositivePrice() {
        ItemConfig config = load("""
                default-price: 0.0
                prices:
                  wheat: 2.0
                  free_item: 0.0
                  broken_item: -5.0
                """);
        assertTrue(config.sellable("wheat"));
        assertFalse(config.sellable("stone"));
        assertFalse(config.sellable("free_item"));
        assertFalse(config.sellable("broken_item"));
    }

    @Test
    void defaultPriceAppliesToUnlistedItems() {
        ItemConfig config = load("""
                default-price: 3.5
                prices: {}
                """);
        assertEquals(3.5, config.price("anything"));
        assertTrue(config.sellable("anything"));
    }

    @Test
    void pricesExcludesNonPositiveEntries() {
        ItemConfig config = load("""
                default-price: 0.0
                prices:
                  wheat: 2.0
                  free_item: 0.0
                  broken_item: -5.0
                """);
        assertEquals(Map.of("wheat", 2.0), config.prices());
    }

    @Test
    void normalizeLowercasesAndTrims() {
        assertEquals("oak_log", ItemConfig.normalize(" Oak_Log "));
        assertEquals("wheat", ItemConfig.normalize("WHEAT"));
    }

    @Test
    void normalizeRejectsBlankAndNull() {
        assertThrows(IllegalArgumentException.class, () -> ItemConfig.normalize("   "));
        assertThrows(NullPointerException.class, () -> ItemConfig.normalize(null));
    }

    @Test
    void missingSectionDefaultsToEmpty() {
        ItemConfig config = load("");
        assertEquals(0.0, config.defaultPrice());
        assertEquals(Map.of(), config.prices());
        assertFalse(config.sellable("wheat"));
    }
}
