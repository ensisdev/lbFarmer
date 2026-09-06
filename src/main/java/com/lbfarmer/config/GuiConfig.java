package com.lbfarmer.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/** Immutable, validated view of one ASCII-layout GUI resource. */
public final class GuiConfig {
    private final String title; private final int rows; private final List<String> layout; private final Map<Character,Item> items; private final Map<String,Item> templates;
    public GuiConfig(FileConfiguration c){Objects.requireNonNull(c);title=c.getString("title","lbFarmer");rows=c.getInt("rows",3);if(rows<1||rows>6)throw new IllegalArgumentException("GUI rows must be 1..6");layout=List.copyOf(c.getStringList("layout"));if(layout.size()!=rows||layout.stream().anyMatch(s->s.length()!=9))throw new IllegalArgumentException("GUI layout must contain "+rows+" rows of 9 characters");Map<Character,Item> parsed=new LinkedHashMap<>();Map<String,Item> named=new LinkedHashMap<>();ConfigurationSection root=c.getConfigurationSection("items");if(root!=null)for(String key:root.getKeys(false)){Item item=readItem(c,"items."+key+".");if(key.length()==1)parsed.put(key.charAt(0),item);else named.put(key,item);}items=Map.copyOf(parsed);templates=Map.copyOf(named);}
    private static Item readItem(FileConfiguration c,String p){Map<String,String> actions=new LinkedHashMap<>();ConfigurationSection act=c.getConfigurationSection(p+"actions");if(act!=null)for(String click:act.getKeys(false)){String value=act.getString(click);if(value!=null&&!value.isBlank())actions.put(click.toUpperCase(Locale.ROOT),value.toLowerCase(Locale.ROOT));}return new Item(c.getString(p+"material","BARRIER"),c.getString(p+"texture_value",c.getString(p+"skull","")),c.getString(p+"name"," "),List.copyOf(c.getStringList(p+"lore")),c.getString(p+"action","none"),Map.copyOf(actions));}
    public String title(){return title;} public String getTitle(String ignored){return title;} public int rows(){return rows;} public List<String> layout(){return layout;} public Map<Character,Item> items(){return items;} public Item item(char key){return items.get(key);} public Item template(String key){return templates.get(key);} public String itemMaterial(String key){return key!=null&&key.length()==1&&items.containsKey(key.charAt(0))?items.get(key.charAt(0)).material():"BARRIER";}
    public record Item(String material,String textureValue,String name,List<String> lore,String action,Map<String,String> actions){}
}
