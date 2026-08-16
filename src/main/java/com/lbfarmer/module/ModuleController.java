package com.lbfarmer.module;

import com.lbfarmer.module.ModuleRegistry.ModuleDescriptor;
import java.util.Collection;

/** Adapter the GUI uses to render module state without depending on future toggling logic. */
public interface ModuleController {
    /** Returns every known module descriptor. */
    Collection<ModuleDescriptor> all();
    /** Returns a descriptor by id, or null. */
    ModuleDescriptor get(String id);
}
