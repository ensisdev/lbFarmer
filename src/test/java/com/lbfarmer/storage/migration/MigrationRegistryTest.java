package com.lbfarmer.storage.migration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MigrationRegistryTest {
    private MigrationRegistry registry;
    private List<String> applied;

    @BeforeEach
    void setUp() {
        registry = new MigrationRegistry();
        applied = new ArrayList<>();
    }

    private DataMigrator migrator(int from, int to) {
        return new DataMigrator() {
            @Override
            public int fromVersion() {
                return from;
            }

            @Override
            public int toVersion() {
                return to;
            }

            @Override
            public void migrate() {
                applied.add(from + "->" + to);
            }
        };
    }

    @Test
    void targetVersionTracksHighestRegisteredStep() {
        assertEquals(0, registry.targetVersion());
        registry.register(migrator(1, 2));
        assertEquals(2, registry.targetVersion());
        registry.register(migrator(2, 3));
        assertEquals(3, registry.targetVersion());
    }

    @Test
    void runsChainInOrder() {
        registry.register(migrator(2, 3));
        registry.register(migrator(1, 2));

        registry.runMigrations(1, 3);
        assertEquals(List.of("1->2", "2->3"), applied);
    }

    @Test
    void skipsStepsAlreadyAtOrAboveTarget() {
        registry.register(migrator(1, 2));
        registry.register(migrator(2, 3));

        registry.runMigrations(3, 3);
        assertEquals(List.of(), applied);

        registry.runMigrations(2, 3);
        assertEquals(List.of("2->3"), applied);

        registry.runMigrations(5, 2);
        assertEquals(List.of("2->3"), applied);
    }

    @Test
    void multiStepMigratorAdvancesPastIntermediateVersions() {
        registry.register(migrator(1, 3));
        registry.runMigrations(1, 3);
        assertEquals(List.of("1->3"), applied);
    }

    @Test
    void missingMigratorInChainFails() {
        registry.register(migrator(2, 3));
        assertThrows(IllegalStateException.class, () -> registry.runMigrations(1, 3));
    }

    @Test
    void stuckMigratorFails() {
        registry.register(migrator(1, 1));
        assertThrows(IllegalStateException.class, () -> registry.runMigrations(1, 2));
    }

    @Test
    void chainEndingBelowTargetFails() {
        registry.register(migrator(1, 2));
        assertThrows(IllegalStateException.class, () -> registry.runMigrations(1, 3));
    }

    @Test
    void nullMigratorIsIgnored() {
        registry.register(null);
        assertEquals(0, registry.targetVersion());
    }
}
