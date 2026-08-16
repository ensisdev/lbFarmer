package com.lbfarmer.gui.framework;

import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;
import java.util.Map;
import java.util.UUID;

/** Inventory holder that owns a single immutable GUI session. */
public class GuiHolder implements InventoryHolder {
    private Inventory inventory; private Map<Integer,GuiButton> buttons=Map.of(); private final UUID viewerId;
    public GuiHolder(){this.viewerId=null;} public GuiHolder(UUID viewerId){this.viewerId=viewerId;}
    public void attach(Inventory inventory,Map<Integer,GuiButton> buttons){if(this.inventory!=null)throw new IllegalStateException("holder already attached");this.inventory=inventory;this.buttons=Map.copyOf(buttons);}
    public UUID viewerId(){return viewerId;} public void onClose(){}
    public void onClick(InventoryClickEvent event){if(event.getClickedInventory()!=inventory)return;GuiButton button=buttons.get(event.getRawSlot());if(button!=null)button.handle(event);}
    @Override public @NotNull Inventory getInventory(){if(inventory==null)throw new IllegalStateException("GUI not built");return inventory;}
}
