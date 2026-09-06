package com.lbfarmer.module;

import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.farmer.FarmerManager;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/** Registers modules and manages their per-farmer lifecycle. */
public final class ModuleManager {
    private final Map<String,FarmerModule> modules=new LinkedHashMap<>();

    /** Registers a farmer module. */
    public void register(FarmerModule module){
        if(module==null)return;
        modules.put(module.getId(),module);
    }

    /** Returns a registered module, or null. */
    public FarmerModule getModule(String id){
        return id==null?null:modules.get(id);
    }

    /** Returns all registered modules. */
    public Collection<FarmerModule> allModules(){
        return modules.values();
    }

    /** Returns whether the module is currently enabled for the farmer. */
    public boolean isEnabled(Farmer farmer,String id){
        return farmer!=null&&farmer.hasModule(id);
    }

    /** Toggles a module for a farmer, invoking its lifecycle callbacks. */
    public void setEnabled(FarmerManager farmers,Farmer farmer,FarmerModule module,boolean enabled){
        if(farmers==null||farmer==null||module==null)return;
        if(farmer.hasModule(module.getId())==enabled)return;
        if(enabled){farmer.setModule(module.getId(),true);module.enable(farmer);}
        else{farmer.setModule(module.getId(),false);module.disable(farmer);}
        farmers.markDirty(farmer.getId());
    }

    /** Re-activates every module a farmer has enabled; called after loading. */
    public void applyLoaded(Farmer farmer){
        if(farmer==null)return;
        for(String id:farmer.getEnabledModules()){
            FarmerModule module=modules.get(id);
            if(module!=null){
                try{module.enable(farmer);}catch(Exception e){/* lifecycle failure is non-fatal */}
            }
        }
    }
}