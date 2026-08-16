package com.lbfarmer.config;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** Centrally copies, parses and transactionally publishes plugin configuration. */
public final class ConfigManager {
    private static final String[] DEFAULTS={"config.yml","lang/en.yml","lang/tr.yml","levels.yml","items.yml","gui/main-gui.yml","gui/manage-gui.yml","gui/buy-gui.yml","gui/users-gui.yml","gui/modules-gui.yml","modules/autosell.yml","modules/autoharvest.yml","modules/spawnerkiller.yml"};
    private final JavaPlugin plugin; private volatile State state;
    public ConfigManager(JavaPlugin plugin){this.plugin=Objects.requireNonNull(plugin);}
    public void load(){for(String path:DEFAULTS)copy(path);reload();}
    public synchronized void reload(){Map<String,YamlConfiguration> files=new LinkedHashMap<>();try{for(String path:DEFAULTS)files.put(path,read(path));MainConfig main=new MainConfig(files.get("config.yml"));String langPath="lang/"+main.language()+".yml";if(!files.containsKey(langPath)){copy(langPath);files.put(langPath,read(langPath));}Map<String,GuiConfig> guis=new LinkedHashMap<>();for(String path:DEFAULTS)if(path.startsWith("gui/"))guis.put(path.substring(4,path.length()-4),new GuiConfig(files.get(path)));state=new State(main,new LangConfig(files.get(langPath)),new LevelsConfig(files.get("levels.yml")),new ItemConfig(files.get("items.yml")),Map.copyOf(guis),Map.copyOf(files));}catch(Exception e){plugin.getLogger().severe("Configuration reload failed; previous state preserved: "+e.getMessage());throw new IllegalStateException("Invalid lbFarmer configuration",e);}}
    private void copy(String path){File target=new File(plugin.getDataFolder(),path);if(target.exists())return;if(plugin.getResource(path)==null)throw new IllegalStateException("Missing bundled resource: "+path);plugin.saveResource(path,false);}
    private YamlConfiguration read(String path)throws IOException,InvalidConfigurationException{File file=new File(plugin.getDataFolder(),path);YamlConfiguration yaml=new YamlConfiguration();try{yaml.load(file);}catch(IOException|InvalidConfigurationException e){throw new InvalidConfigurationException("Failed file '"+path+"': "+e.getMessage(),e);}return yaml;}
    private State require(){return Objects.requireNonNull(state,"configuration not loaded");} public MainConfig main(){return require().main;} public LangConfig lang(){return require().lang;} public LevelsConfig levels(){return require().levels;} public ItemConfig items(){return require().items;} public GuiConfig gui(String name){GuiConfig value=require().guis.get(name);if(value==null)throw new IllegalArgumentException("unknown GUI: "+name);return value;} public YamlConfiguration rawResource(String path){YamlConfiguration value=require().files.get(path);if(value==null)throw new IllegalArgumentException("unknown resource: "+path);return value;} public YamlConfiguration moduleRaw(String id){return rawResource("modules/"+id+".yml");}
    private record State(MainConfig main,LangConfig lang,LevelsConfig levels,ItemConfig items,Map<String,GuiConfig> guis,Map<String,YamlConfiguration> files){}
}
