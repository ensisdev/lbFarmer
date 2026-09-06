package com.lbfarmer.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemBuilderTest {
    private ServerMock server;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void buildsStackWithMaterialAndAmount() {
        ItemStack item = new ItemBuilder(Material.DIAMOND).amount(5).build();
        assertEquals(Material.DIAMOND, item.getType());
        assertEquals(5, item.getAmount());
    }

    @Test
    void amountIsClampedToValidRange() {
        assertEquals(1, new ItemBuilder(Material.DIAMOND).amount(0).build().getAmount());
        assertEquals(1, new ItemBuilder(Material.DIAMOND).amount(-3).build().getAmount());
        assertEquals(Material.DIAMOND.getMaxStackSize(),
                new ItemBuilder(Material.DIAMOND).amount(1000).build().getAmount());
    }

    @Test
    void nameAndLoreAreApplied() {
        ItemStack item = new ItemBuilder(Material.IRON_INGOT)
                .name(Component.text("Auto Farmer", NamedTextColor.GOLD))
                .lore(List.of(
                        Component.text("Line one", NamedTextColor.GRAY),
                        Component.text("Line two", NamedTextColor.GRAY)))
                .build();

        assertNotNull(item.getItemMeta());
        assertEquals(Component.text("Auto Farmer", NamedTextColor.GOLD), item.getItemMeta().displayName());
        assertEquals(2, item.getItemMeta().getLore().size());
    }

    @Test
    void flagsAndModelDataAreApplied() {
        ItemStack item = new ItemBuilder(Material.STONE)
                .flags(ItemFlag.HIDE_ATTRIBUTES)
                .customModelData(7)
                .build();

        assertTrue(item.getItemMeta().hasItemFlag(ItemFlag.HIDE_ATTRIBUTES));
        assertTrue(item.getItemMeta().hasCustomModelData());
        assertEquals(7, item.getItemMeta().getCustomModelData());
    }

    @Test
    void buildReturnsIndependentCopies() {
        ItemBuilder builder = new ItemBuilder(Material.STONE).amount(1);
        ItemStack first = builder.build();
        first.setAmount(32);

        assertEquals(1, builder.build().getAmount());
        assertFalse(first == builder.build());
    }
}
