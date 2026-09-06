package com.lbfarmer.gui.framework;

import com.lbfarmer.config.GuiConfig;
import com.lbfarmer.util.MessageUtil;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import java.util.*;
import java.util.function.Consumer;
import org.bukkit.event.inventory.InventoryClickEvent;

/** Renders configured ASCII layouts with safe material/head fallbacks. */
public final class ConfigGuiFactory {
    private final JavaPlugin plugin;
    public ConfigGuiFactory(JavaPlugin plugin){this.plugin=Objects.requireNonNull(plugin);}
    public GuiBuilder builder(GuiConfig config,GuiHolder holder,Map<String,?> values,Map<String,Consumer<InventoryClickEvent>> actions){GuiBuilder builder=new GuiBuilder(config.rows(),MessageUtil.component(config.title(),values)).layout(config.layout());Set<Character> used=new HashSet<>();config.layout().forEach(line->line.chars().forEach(i->used.add((char)i)));for(char key:used){if(Character.isWhitespace(key))continue;GuiConfig.Item def=config.item(key);if(def==null){plugin.getLogger().warning("GUI layout references undefined character '"+key+"'; using safe filler");builder.map(key,item(new GuiConfig.Item("GRAY_STAINED_GLASS_PANE",""," ",List.of(),"none",Map.of()),values),e->{});continue;}Consumer<InventoryClickEvent> action=actions.getOrDefault(def.action().toLowerCase(Locale.ROOT),e->{});builder.map(key,item(def,values),action);}return builder;}
    public ItemStack item(GuiConfig.Item def,Map<String,?> values){ItemStack stack;try{stack=!def.textureValue().isBlank()?SkullTextureUtil.create(def.textureValue()):new ItemStack(material(def.material()));}catch(RuntimeException e){plugin.getLogger().warning("Invalid GUI item '"+def.material()+"': "+e.getMessage()+"; using BARRIER");stack=new ItemStack(Material.BARRIER);}ItemMeta meta=stack.getItemMeta();if(meta!=null){meta.displayName(MessageUtil.component(def.name(),values));if(!def.lore().isEmpty())meta.lore(def.lore().stream().map(line->MessageUtil.component(line,values)).toList());stack.setItemMeta(meta);}return stack;}
    private Material material(String value){Material result=Material.matchMaterial(Objects.requireNonNullElse(value,"BARRIER"));if(result==null||!result.isItem())throw new IllegalArgumentException("unknown material "+value);return result;}
}
