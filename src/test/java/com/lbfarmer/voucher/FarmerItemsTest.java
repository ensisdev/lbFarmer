package com.lbfarmer.voucher;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.plugin.PluginMock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class FarmerItemsTest {
    private ServerMock server;
    private PluginMock plugin;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.createMockPlugin();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void voucherTagRoundTrip() {
        ItemStack item = FarmerItems.voucher(plugin, 3);
        assertEquals(Material.PAPER, item.getType());
        assertEquals(3, FarmerItems.voucherLevel(item));
        assertNull(FarmerItems.eggLevel(item));
    }

    @Test
    void eggTagRoundTrip() {
        ItemStack item = FarmerItems.egg(plugin, 2);
        assertEquals(Material.EGG, item.getType());
        assertEquals(2, FarmerItems.eggLevel(item));
        assertNull(FarmerItems.voucherLevel(item));
    }

    @Test
    void untaggedItemsReturnNull() {
        assertNull(FarmerItems.voucherLevel(new ItemStack(Material.PAPER)));
        assertNull(FarmerItems.eggLevel(new ItemStack(Material.EGG)));
        assertNull(FarmerItems.voucherLevel(null));
        assertNull(FarmerItems.eggLevel(null));
    }

    @Test
    void levelIsClampedToRange() {
        assertEquals(1, FarmerItems.clamp(0, 5));
        assertEquals(1, FarmerItems.clamp(-2, 5));
        assertEquals(5, FarmerItems.clamp(9, 5));
        assertEquals(3, FarmerItems.clamp(3, 5));
    }
}
