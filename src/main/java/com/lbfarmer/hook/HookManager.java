package com.lbfarmer.hook;

import com.lbfarmer.config.MainConfig;
import com.lbfarmer.hook.economy.*;
import com.lbfarmer.hook.hologram.*;
import com.lbfarmer.hook.item.*;
import com.lbfarmer.hook.region.*;
import com.lbfarmer.hook.skyblock.*;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;
import java.util.*;

/** Detects, selects, exposes and closes supported integrations. */
public final class HookManager implements AutoCloseable {
    private final JavaPlugin plugin; private final MainConfig config;
    private EconomyHook economy; private RegionHook region; private SkyblockHook skyblock; private CustomItemHook customItems; private HologramHook holograms;
    public HookManager(JavaPlugin plugin, MainConfig config) { this.plugin=Objects.requireNonNull(plugin); this.config=Objects.requireNonNull(config); }

    public void initialize() {
        close();
        RegisteredServiceProvider<Economy> registration = plugin.getServer().getServicesManager().getRegistration(Economy.class);
        if (registration == null || registration.getProvider() == null) throw new IllegalStateException("Vault is installed but no Economy provider is registered. Install and configure a Vault-compatible economy plugin.");
        economy = new VaultEconomyHook(registration.getProvider());
        if (!economy.isAvailable()) plugin.getLogger().warning("The Vault economy provider ("+registration.getProvider().getName()+") is not enabled yet; it is loading after this plugin, so economy operations will work once it finishes starting.");
        region = selectRegion(); skyblock = firstAvailable(List.of(new SuperiorSkyblockHook(), new BentoBoxHook(), new AskyblockHook()));
        customItems = firstAvailable(List.of(new ItemsAdderHook(), new OraxenHook()));
        HologramHook candidate = new DecentHologramsHook(); holograms = candidate.isAvailable() ? candidate : null;
        plugin.getLogger().info("Hook economy: Vault/"+registration.getProvider().getName());
        log("region", region == null ? null : region.providerName()); log("skyblock", skyblock == null ? null : skyblock.providerName());
        log("custom-items", customItems == null ? null : customItems.providerName()); log("holograms", holograms == null ? null : holograms.providerName());
    }
    private RegionHook selectRegion() {
        String wanted = config.regionProvider().toLowerCase(Locale.ROOT);
        List<RegionHook> hooks = switch (wanted) {
            case "worldguard" -> List.of(new WorldGuardHook()); case "towny" -> List.of(new TownyHook());
            case "griefprevention" -> List.of(new GriefPreventionHook()); default -> List.of(new WorldGuardHook(), new TownyHook(), new GriefPreventionHook());
        };
        return firstAvailable(hooks);
    }
    private <T> T firstAvailable(List<T> values) {
        for (T value : values) {
            boolean available;
            if (value instanceof RegionHook regionHook) available = regionHook.isAvailable();
            else if (value instanceof SkyblockHook skyblockHook) available = skyblockHook.isAvailable();
            else available = value instanceof CustomItemHook itemHook && itemHook.isAvailable();
            if (available) return value;
        }
        return null;
    }
    private void log(String type, String provider) { plugin.getLogger().info("Hook "+type+": "+(provider == null ? "inactive" : provider)); }
    public EconomyHook economy() { if (economy == null) throw new IllegalStateException("Hooks are not initialized"); return economy; }
    public Optional<RegionHook> region() { return Optional.ofNullable(region); }
    public Optional<SkyblockHook> skyblock() { return Optional.ofNullable(skyblock); }
    public Optional<CustomItemHook> customItems() { return Optional.ofNullable(customItems); }
    public Optional<HologramHook> holograms() { return Optional.ofNullable(holograms); }
    @Override public void close() { if (region != null) region.close(); economy=null; region=null; skyblock=null; customItems=null; holograms=null; }
    public void shutdown() { close(); }
}
