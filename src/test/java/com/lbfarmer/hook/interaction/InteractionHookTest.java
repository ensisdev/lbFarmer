package com.lbfarmer.hook.interaction;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InteractionHookTest {
    @BeforeEach
    void setUp() {
        MockBukkit.mock();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }
    @Test
    void noneHookIsSafeFallback() {
        NoneInteractionHook hook = new NoneInteractionHook();
        assertEquals("none", hook.providerName());
        assertTrue(hook.isAvailable());
        UUID id = UUID.randomUUID();
        hook.create(id, new NpcSpec("Farmer", "VILLAGER", false, "FARMER",
                false, "BLUE", "", "", "", 1.0f, false), null);
        hook.delete(id);
        assertFalse(hook.exists(id));
        assertTrue(hook.farmerIdOf(null).isEmpty());
    }

    @Test
    void unavailableProvidersAreFailClosed() {
        // No NPC plugins on the test classpath/server: every provider must report unavailable
        // and every mutating call must be a silent no-op.
        for (InteractionHook hook : new InteractionHook[]{
                new CitizensHook(), new FancyNpcsHook(), new ZNPCsPlusHook()}) {
            assertFalse(hook.isAvailable());
            UUID id = UUID.randomUUID();
            hook.create(id, new NpcSpec("Farmer", "VILLAGER", false, "FARMER",
                    false, "BLUE", "", "", "", 1.0f, false), null);
            hook.delete(id);
            assertFalse(hook.exists(id));
            assertTrue(hook.farmerIdOf(null).isEmpty());
        }
    }

    @Test
    void specNormalizesUnknownTypes() {
        NpcSpec spec = new NpcSpec("x", "NOT_A_TYPE", false, "FARMER",
                false, "BLUE", "", "", "", 0f, false);
        assertEquals("VILLAGER", spec.entityType());
        assertEquals(1.0f, spec.scale());
        assertEquals("lbfarmer-00000000-0000-0000-0000-000000000abc",
                NpcSpec.key(UUID.fromString("00000000-0000-0000-0000-000000000abc")));
    }
}
