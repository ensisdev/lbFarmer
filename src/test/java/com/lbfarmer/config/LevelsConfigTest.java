package com.lbfarmer.config;

import com.lbfarmer.farmer.FarmerLevel;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.StringReader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LevelsConfigTest {
    private static final String VALID_YAML = """
            levels:
              '1':
                capacity: 1000
                upgrade-price: 5000.0
                permission: ''
                tax-rate: 0.10
              '2':
                capacity: 5000
                upgrade-price: 15000.0
                permission: lbfarmer.level.2
                tax-rate: 0.08
              '3':
                capacity: 25000
                upgrade-price: 0.0
                permission: lbfarmer.level.3
                tax-rate: 0.05
            """;

    private LevelsConfig load(String yaml) {
        return new LevelsConfig(YamlConfiguration.loadConfiguration(new StringReader(yaml)));
    }

    @Test
    void parsesAllLevels() {
        LevelsConfig config = load(VALID_YAML);
        assertEquals(java.util.Set.of(1, 2, 3), config.all().keySet());

        FarmerLevel level2 = config.getLevel(2);
        assertEquals(2, level2.level());
        assertEquals(5000, level2.capacity());
        assertEquals(15000.0, level2.upgradePrice());
        assertEquals("lbfarmer.level.2", level2.permission());
        assertEquals(0.08, level2.taxRate(), 1e-9);
    }

    @Test
    void missingOptionalFieldsUseDefaults() {
        LevelsConfig config = load("""
                levels:
                  '1':
                    capacity: 100
                """);
        FarmerLevel level = config.getLevel(1);
        assertEquals(0.0, level.upgradePrice());
        assertEquals("", level.permission());
        assertEquals(0.0, level.taxRate());
    }

    @Test
    void unknownLevelThrows() {
        LevelsConfig config = load(VALID_YAML);
        assertThrows(IllegalArgumentException.class, () -> config.getLevel(99));
    }

    @Test
    void missingLevelsSectionThrows() {
        assertThrows(IllegalArgumentException.class, () -> load(""));
    }

    @Test
    void missingLevelOneThrows() {
        assertThrows(IllegalArgumentException.class, () -> load("""
                levels:
                  '2':
                    capacity: 100
                """));
    }

    @Test
    void nonNumericLevelKeyThrows() {
        assertThrows(IllegalArgumentException.class, () -> load("""
                levels:
                  abc:
                    capacity: 100
                """));
    }

    @Test
    void invalidLevelValuesThrow() {
        assertThrows(IllegalArgumentException.class, () -> load("""
                levels:
                  '1':
                    capacity: -5
                """));
        assertThrows(IllegalArgumentException.class, () -> load("""
                levels:
                  '1':
                    capacity: 100
                    tax-rate: 2.0
                """));
    }
}
