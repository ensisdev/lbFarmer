package com.lbfarmer.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import java.util.*;

/** Immutable, validated view of one ASCII-layout GUI resource. */
public final class GuiConfig {
    private final String title; private final int rows; private final List<String> layout; private final Map<Character,Item> items;
    public GuiConfig(FileConfiguration c){Objects.requireNonNull(c);title=c.getString("title","lbFarmer");rows=c.getInt("rows",3);if(rows<1||rows>6)throw new IllegalArgumentException("GUI rows must be 1..6");layout=List.copyOf(c.getStringList("layout"));if(layout.size()!=rows||layout.stream().anyMatch(s->s.length()!=9))throw new IllegalArgumentException("GUI layout must contain "+rows+" rows of 9 characters");Map<Character,Item> parsed=new LinkedHashMap<>();ConfigurationSection root=c.getConfigurationSection("items");if(root!=null)for(String key:root.getKeys(false)){if(key.length()!=1)throw new IllegalArgumentException("GUI item key must be one character: "+key);String p="items."+key+".";parsed.put(key.charAt(0),new Item(c.getString(p+"material","BARRIER"),c.getString(p+"texture_value",c.getString(p+"skull","")),c.getString(p+"name"," "),List.copyOf(c.getStringList(p+"lore")),c.getString(p+"action","none")));}items=Map.copyOf(parsed);}
    public String title(){return title;} public String getTitle(String ignored){return title;} public int rows(){return rows;} public List<String> layout(){return layout;} public Map<Character,Item> items(){return items;} public Item item(char key){return items.get(key);} public String itemMaterial(String key){return key!=null&&key.length()==1&&items.containsKey(key.charAt(0))?items.get(key.charAt(0)).material():"BARRIER";}
    public record Item(String material,String textureValue,String name,List<String> lore,String action){}
}
