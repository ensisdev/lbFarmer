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

    private final Map<String,ModuleDescriptor> modules;

    public ModuleRegistry(ConfigManager configs){
        Map<String,ModuleDescriptor> known=new LinkedHashMap<>();
        for(String id:java.util.List.of("autosell","autoharvest","spawnerkiller")){
            String display=switch(id){
                case "autosell"->"AutoSell";
                case "autoharvest"->"AutoHarvest";
                default->"SpawnerKiller";
            };
            boolean enabledByDefault=false;
            try{enabledByDefault=configs.moduleRaw(id).getBoolean("enabled",false);}catch(Exception ignored){}
            known.put(id,new ModuleDescriptor(id,display,true,enabledByDefault,"lbfarmer.module."+id));
        }
        modules=Map.copyOf(known);
    }

    @Override public Collection<ModuleDescriptor> all(){return modules.values();}
    @Override public ModuleDescriptor get(String id){return id==null?null:modules.get(id.toLowerCase(Locale.ROOT));}
}