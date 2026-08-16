package com.lbfarmer.gui.framework;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import java.util.*;
import java.util.function.Consumer;
import org.bukkit.event.inventory.InventoryClickEvent;

/** Builds validated ASCII-layout inventory menus. */
public final class GuiBuilder {
    private final int rows; private final Component title; private final Map<Integer,GuiButton> buttons=new HashMap<>(); private final Map<Character,Definition> mapping=new HashMap<>(); private List<String> layout=List.of(); private ItemStack filler;
    public GuiBuilder(int rows,Component title){if(rows<1||rows>6)throw new IllegalArgumentException("rows must be 1..6");this.rows=rows;this.title=Objects.requireNonNull(title);}
    public GuiBuilder layout(List<String> lines){if(lines.size()!=rows||lines.stream().anyMatch(s->s.length()!=9))throw new IllegalArgumentException("layout must have "+rows+" rows of 9");layout=List.copyOf(lines);return this;}
    public GuiBuilder map(char key,ItemStack icon,Consumer<InventoryClickEvent> action){if(Character.isWhitespace(key))throw new IllegalArgumentException("whitespace mapping");mapping.put(key,new Definition(icon.clone(),action));return this;}
    public GuiBuilder button(GuiButton button){if(button.getSlot()>=rows*9)throw new IllegalArgumentException("slot outside inventory");buttons.put(button.getSlot(),button);return this;}
    public GuiBuilder filler(ItemStack item){filler=item==null?null:item.clone();return this;}
    public GuiBuilder slot(int slot,ItemStack icon,Consumer<InventoryClickEvent> action){if(slot<0||slot>=rows*9)throw new IllegalArgumentException("slot outside inventory");buttons.put(slot,new GuiButton(slot,icon,action));return this;}
    public java.util.List<Integer> contentSlots(char key){java.util.List<Integer> slots=new java.util.ArrayList<>();for(int r=0;r<layout.size();r++)for(int c=0;c<9;c++)if(layout.get(r).charAt(c)==key)slots.add(r*9+c);return slots;}
    public Inventory build(GuiHolder holder){Map<Integer,GuiButton> resolved=new HashMap<>();for(int r=0;r<layout.size();r++)for(int c=0;c<9;c++){Definition d=mapping.get(layout.get(r).charAt(c));if(d!=null)resolved.put(r*9+c,new GuiButton(r*9+c,d.icon,d.action));}resolved.putAll(buttons);Inventory inv=Bukkit.createInventory(holder,rows*9,title);if(filler!=null)for(int i=0;i<inv.getSize();i++)inv.setItem(i,filler.clone());resolved.forEach((s,b)->inv.setItem(s,b.getIcon()));holder.attach(inv,resolved);return inv;}
    private record Definition(ItemStack icon,Consumer<InventoryClickEvent> action){}
}
