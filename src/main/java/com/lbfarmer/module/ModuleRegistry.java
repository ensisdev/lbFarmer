package com.lbfarmer.module;

import com.lbfarmer.config.ConfigManager;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** Read-only catalogue of known modules, backed by the module configuration. */
public final class ModuleRegistry implements ModuleController {
    /** Descriptor shown by the modules menu. */
    public record ModuleDescriptor(String id,String displayName,boolean available,boolean enabledByDefault,String permission){}

    private final Map<String,ModuleDescriptor> modules = new LinkedHashMap<>();

    public ModuleRegistry(ConfigManager configs){
        for(String id:java.util.List.of("autosell","autoharvest","spawnerkiller","autodeposit","compactor","magnet","xpcollector","production")){
            String display=switch(id){
                case "autosell"->"AutoSell";
                case "autoharvest"->"AutoHarvest";
                case "spawnerkiller"->"SpawnerKiller";
                case "autodeposit"->"AutoDeposit";
                case "compactor"->"Compactor";
                case "xpcollector"->"XP Collector";
                case "production"->"Production";
                default->"Magnet";
            };
            boolean enabledByDefault=false;
            try{enabledByDefault=configs.moduleRaw(id).getBoolean("enabled",false);}catch(Exception ignored){}
            modules.put(id,new ModuleDescriptor(id,display,true,enabledByDefault,"lbfarmer.module."+id));
        }
    }

    /** Registers a third-party module descriptor (external jars). */
    public void registerExternal(String id,String displayName,String permission,boolean enabledByDefault){
        if(id==null||id.isBlank())return;
        String key=id.toLowerCase(Locale.ROOT);
        modules.put(key,new ModuleDescriptor(key,
                displayName==null||displayName.isBlank()?key:displayName,
                true,enabledByDefault,
                permission==null||permission.isBlank()?"lbfarmer.module."+key:permission));
    }

    @Override public Collection<ModuleDescriptor> all(){return List.copyOf(modules.values());}
    @Override public ModuleDescriptor get(String id){return id==null?null:modules.get(id.toLowerCase(Locale.ROOT));}
}