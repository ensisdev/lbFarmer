package com.lbfarmer.module;

import com.lbfarmer.farmer.Farmer;

/** Extension point for optional farmer automation features. */
public interface FarmerModule {
    /** Returns the stable module identifier. */
    String getId();

    /** Returns a human-readable module name. */
    String getDisplayName();

    /** Returns whether the module should be enabled by default (config-driven). */
    default boolean isEnabledByDefault(){return false;}

    /** Enables this module for a farmer. */
    void enable(Farmer farmer);

    /** Disables this module for a farmer. */
    void disable(Farmer farmer);

    /** Periodically invoked while the module is enabled for the farmer. */
    default void tick(Farmer farmer,ModuleService service){}
}