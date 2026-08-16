package com.lbfarmer.util;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import java.util.List;
import java.util.Objects;

/** Fluent, clone-safe item helper. */
public final class ItemBuilder {
    private final ItemStack item;
    public ItemBuilder(Material material){item=new ItemStack(Objects.requireNonNull(material));} public ItemBuilder(ItemStack item){this.item=Objects.requireNonNull(item).clone();}
    public ItemBuilder amount(int amount){item.setAmount(Math.max(1,Math.min(item.getMaxStackSize(),amount)));return this;}
    public ItemBuilder name(Component name){item.editMeta(m->m.displayName(name));return this;}
    public ItemBuilder lore(List<Component> lore){item.editMeta(m->m.lore(List.copyOf(lore)));return this;}
    public ItemBuilder customModelData(int data){item.editMeta(m->m.setCustomModelData(data));return this;}
    public ItemBuilder flags(ItemFlag... flags){item.editMeta(m->m.addItemFlags(flags));return this;}
    public ItemStack build(){return item.clone();}
}
