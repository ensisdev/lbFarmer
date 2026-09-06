package com.lbfarmer.config;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Centrally copies, parses and transactionally publishes plugin configuration. */
public final class ConfigManager {
    private static final String[] DEFAULTS={"config.yml","lang/en.yml","lang/tr.yml","levels.yml","items.yml","collected-materials.yml","default-levels.yml","conversions.yml","hologram.yml","npc.yml","gui/main-gui.yml","gui/manage-gui.yml","gui/buy-gui.yml","gui/users-gui.yml","gui/modules-gui.yml","gui/top-gui.yml","gui/relocate-gui.yml","gui/admin-gui.yml","gui/stats-gui.yml","gui/logs-gui.yml","gui/permissions-gui.yml","gui/appearance-gui.yml","gui/product-gui.yml","gui/conversions-gui.yml","modules/autosell.yml","modules/autoharvest.yml","modules/spawnerkiller.yml","modules/autodeposit.yml","modules/compactor.yml","modules/magnet.yml","modules/xpcollector.yml","modules/production.yml"};
    private final JavaPlugin plugin; private volatile State state;
    public ConfigManager(JavaPlugin plugin){this.plugin=Objects.requireNonNull(plugin);}
    public void load(){for(String path:DEFAULTS)copy(path);reload();}
    public synchronized void reload(){try{for(String path:DEFAULTS)copy(path);for(String path:DEFAULTS)mergeMissingKeys(path);MainConfig main=new MainConfig(read("config.yml"));String langPath="lang/"+main.language()+".yml";copy(langPath);Set<String> langPaths=new LinkedHashSet<>();for(String path:DEFAULTS)if(path.startsWith("lang/"))langPaths.add(path);langPaths.add(langPath);for(String path:langPaths)mergeMissingKeys(path);Map<String,YamlConfiguration> files=new LinkedHashMap<>();for(String path:DEFAULTS)files.put(path,read(path));if(!files.containsKey(langPath))files.put(langPath,read(langPath));Map<String,GuiConfig> guis=new LinkedHashMap<>();for(String path:DEFAULTS)if(path.startsWith("gui/"))guis.put(path.substring(4,path.length()-4),new GuiConfig(files.get(path)));state=new State(main,new LangConfig(files.get(langPath),readBundled(langPath)),new LevelsConfig(files.get("levels.yml")),new ItemConfig(files.get("items.yml")),new ProductConfig(files.get("collected-materials.yml"),files.get("default-levels.yml")),new ConversionConfig(files.get("conversions.yml")),new HologramConfig(files.get("hologram.yml")),new AppearanceConfig(files.get("npc.yml")),Map.copyOf(guis),Map.copyOf(files));}catch(Exception e){plugin.getLogger().severe("Configuration reload failed; previous state preserved: "+e.getMessage());throw new IllegalStateException("Invalid lbFarmer configuration",e);}}
    private void copy(String path){File target=new File(plugin.getDataFolder(),path);if(target.exists())return;if(plugin.getResource(path)==null)throw new IllegalStateException("Missing bundled resource: "+path);plugin.saveResource(path,false);}
    /** Merges keys present in the bundled resource but absent from the user's file (uxmFarmer ConfigUpdater parity). */
    private void mergeMissingKeys(String path){mergeMissingLangKeys(path);}
    /** Merges keys present in the bundled lang resource but absent from the user's file on disk; lang files only. */
    private void mergeMissingLangKeys(String path){File target=new File(plugin.getDataFolder(),path);if(!target.isFile())return;try(InputStream resource=plugin.getResource(path)){if(resource==null)return;YamlConfiguration bundled=YamlConfiguration.loadConfiguration(new InputStreamReader(resource,StandardCharsets.UTF_8));YamlConfiguration user=YamlConfiguration.loadConfiguration(target);int added=0;for(String key:bundled.getKeys(true)){if(bundled.isConfigurationSection(key)||user.contains(key))continue;user.set(key,bundled.get(key));added++;}if(added>0){user.save(target);plugin.getLogger().info("Added "+added+" missing config key(s) to "+path);}}catch(Exception e){plugin.getLogger().warning("Configuration file '"+path+"' could not be updated with new keys: "+e.getMessage());}}
    /** Loads a bundled resource as YAML, or null when unavailable. */
    private YamlConfiguration readBundled(String path){try(InputStream resource=plugin.getResource(path)){if(resource==null)return null;return YamlConfiguration.loadConfiguration(new InputStreamReader(resource,StandardCharsets.UTF_8));}catch(Exception e){return null;}}
    private YamlConfiguration read(String path)throws IOException,InvalidConfigurationException{File file=new File(plugin.getDataFolder(),path);YamlConfiguration yaml=new YamlConfiguration();try{yaml.load(file);}catch(IOException|InvalidConfigurationException e){throw new InvalidConfigurationException("Failed file '"+path+"': "+e.getMessage(),e);}return yaml;}
    private State require(){return Objects.requireNonNull(state,"configuration not loaded");} public MainConfig main(){return require().main;} public LangConfig lang(){return require().lang;} public LevelsConfig levels(){return require().levels;} public ItemConfig items(){return require().items;} public ProductConfig products(){return require().products;} public ConversionConfig conversions(){return require().conversions;} public HologramConfig holograms(){return require().holograms;} public AppearanceConfig appearance(){return require().appearance;} public GuiConfig gui(String name){GuiConfig value=require().guis.get(name);if(value==null)throw new IllegalArgumentException("unknown GUI: "+name);return value;} public YamlConfiguration rawResource(String path){YamlConfiguration value=require().files.get(path);if(value==null)throw new IllegalArgumentException("unknown resource: "+path);return value;} public YamlConfiguration moduleRaw(String id){return rawResource("modules/"+id+".yml");}
    private record State(MainConfig main,LangConfig lang,LevelsConfig levels,ItemConfig items,ProductConfig products,ConversionConfig conversions,HologramConfig holograms,AppearanceConfig appearance,Map<String,GuiConfig> guis,Map<String,YamlConfiguration> files){}
}
