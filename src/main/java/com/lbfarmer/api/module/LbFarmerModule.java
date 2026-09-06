package com.lbfarmer.api.module;

import com.lbfarmer.farmer.Farmer;

/**
 * Public module contract for third-party jars dropped into
 * {@code plugins/lbFarmer/modules/*.jar} (Farmer-v6 module ecosystem parity).
 *
 * <p>Implementation requirements for external jars:</p>
 * <ul>
 *   <li>Implement this interface in a public class with a public no-arg constructor.</li>
 *   <li>Register it via {@code META-INF/services/com.lbfarmer.api.module.LbFarmerModule}.</li>
 *   <li>Shade (do not include) the Bukkit API; compile against Paper 1.21.</li>
 * </ul>
 */
public interface LbFarmerModule {
    /** Stable lowercase id, e.g. {@code autosmelt}. Used for per-farmer toggles. */
    String getId();

    /** Human-readable name shown in the modules menu. */
    String getDisplayName();

    /** Whether farmers created after install start with this module on. */
    default boolean isEnabledByDefault() { return false; }

    /** Permission required to toggle, e.g. {@code lbfarmer.module.autosmelt}. */
    default String permission() { return "lbfarmer.module." + getId(); }

    /** Called once when the module jar is loaded. */
    default void onLoad() { }

    /** Called once when lbFarmer disables. */
    default void onUnload() { }

    /** Called when the module is enabled for a farmer. */
    default void enable(Farmer farmer) { }

    /** Called when the module is disabled for a farmer. */
    default void disable(Farmer farmer) { }

    /** Periodic work; runs on the farmer's region thread via ModuleService. */
    default void tick(Farmer farmer) { }
}
