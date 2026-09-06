package com.lbfarmer.hook;

import com.lbfarmer.config.MainConfig;
import com.lbfarmer.hook.economy.*;
import com.lbfarmer.hook.hologram.*;
import com.lbfarmer.hook.interaction.*;
import com.lbfarmer.hook.item.*;
import com.lbfarmer.hook.permission.*;
import com.lbfarmer.hook.price.*;
import com.lbfarmer.hook.region.*;
import com.lbfarmer.hook.skyblock.*;
import com.lbfarmer.hook.stacker.*;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;
import java.util.*;

/** Detects, selects, exposes and closes supported integrations. */
public final class HookManager implements AutoCloseable {
    private final JavaPlugin plugin; private final MainConfig config;
    private EconomyHook economy; private RegionHook region; private SkyblockHook skyblock; private CustomItemHook customItems; private HologramHook holograms;
    private PriceHook prices; private StackerHook stacker; private PermissionHook permissions;
    private InteractionHook interaction;
    private com.lbfarmer.config.ItemConfig itemConfig; private com.lbfarmer.config.ProductConfig productConfig;
    public void setCatalog(com.lbfarmer.config.ItemConfig items, com.lbfarmer.config.ProductConfig products) { this.itemConfig = items; this.productConfig = products; }

    /** Re-resolves the price source after a config reload (region/economy hooks require restart). */
    public void refreshCatalog(com.lbfarmer.config.ItemConfig items, com.lbfarmer.config.ProductConfig products) {
        setCatalog(items, products);
        prices = selectPrice();
    }
    public HookManager(JavaPlugin plugin, MainConfig config) { this.plugin=Objects.requireNonNull(plugin); this.config=Objects.requireNonNull(config); }

    public void initialize() {
        close();
        economy = selectEconomy();
        region = selectRegion(); skyblock = firstAvailableSkyblock(List.of(new SuperiorSkyblockHook(), new BentoBoxHook(), new IridiumSkyblockHook(), new AskyblockHook(), new FabledSkyblockHook(), new DeluxeSkyblockHook()));
        customItems = firstAvailable(List.of(new ItemsAdderHook(), new OraxenHook()));
        holograms = new TextDisplayHook();
        prices = selectPrice();
        stacker = firstAvailableStacker(List.of(
                new ReflectiveStackerHook("RoseStacker", "dev.rosewood.rosestacker.RoseStacker"),
                new ReflectiveStackerHook("WildStacker", "com.bgsoftware.wildstacker.api.WildStackerAPI")));
        PermissionHook luck = new LuckPermsPermissionHook();
        permissions = luck.isAvailable() ? luck : new DefaultPermissionHook();
        interaction = selectInteraction();
        plugin.getLogger().info("Hook economy: "+economyName());
        log("region", region == null ? null : region.providerName()); log("skyblock", skyblock == null ? null : skyblock.providerName());
        log("custom-items", customItems == null ? null : customItems.providerName()); log("holograms", holograms == null ? null : holograms.providerName());
        log("price", prices == null ? null : prices.providerName()); log("stacker", stacker == null ? null : stacker.providerName());
        log("permissions", permissions == null ? null : permissions.providerName());
        log("interaction", interaction == null ? null : interaction.providerName());
    }

    private InteractionHook selectInteraction() {
        String wanted = config.interactionHook();
        java.util.List<InteractionHook> hooks = switch (wanted) {
            case "none" -> java.util.List.of(new NoneInteractionHook());
            case "citizens" -> java.util.List.of(new CitizensHook());
            case "fancy", "fancynpcs" -> java.util.List.of(new FancyNpcsHook());
            case "znpcs", "znpcsplus" -> java.util.List.of(new ZNPCsPlusHook());
            default -> java.util.List.of(new CitizensHook(), new FancyNpcsHook(), new ZNPCsPlusHook(),
                    new NoneInteractionHook());
        };
        for (InteractionHook hook : hooks) {
            try {
                if (hook.isAvailable()) return hook;
            } catch (Exception | LinkageError ignored) { }
        }
        return new NoneInteractionHook();
    }

    private EconomyHook selectEconomy() {
        String wanted = config.moneyHook();
        EconomyHook vault = vaultHook();
        EconomyHook points = new PlayerPointsHook();
        return switch (wanted) {
            case "vault" -> vault != null ? vault
                    : failEconomy("hooks.money=vault but no Vault economy provider is registered.");
            case "playerpoints" -> points.isAvailable() ? points
                    : failEconomy("hooks.money=playerpoints but PlayerPoints is not installed/enabled.");
            default -> {
                if (vault != null) yield vault;
                if (points.isAvailable()) {
                    plugin.getLogger().info("No Vault economy found; using PlayerPoints.");
                    yield points;
                }
                throw new IllegalStateException("No economy provider found. Install Vault + an economy plugin or PlayerPoints (hooks.money: auto/vault/playerpoints).");
            }
        };
    }

    private EconomyHook vaultHook() {
        try {
            RegisteredServiceProvider<Economy> registration = plugin.getServer().getServicesManager().getRegistration(Economy.class);
            if (registration == null || registration.getProvider() == null) return null;
            EconomyHook hook = new VaultEconomyHook(registration.getProvider());
            if (!hook.isAvailable())
                plugin.getLogger().warning("The Vault economy provider ("+registration.getProvider().getName()+") is not enabled yet; economy operations will work once it finishes starting.");
            return hook;
        } catch (NoClassDefFoundError e) {
            return null;
        }
    }

    private EconomyHook failEconomy(String message) { throw new IllegalStateException(message); }

    private String economyName() {
        if (economy instanceof VaultEconomyHook) return "Vault";
        if (economy instanceof PlayerPointsHook) return "PlayerPoints";
        return economy == null ? "none" : economy.getClass().getSimpleName();
    }
    private RegionHook selectRegion() {
        String wanted = config.regionProvider().toLowerCase(Locale.ROOT);
        List<RegionHook> hooks = switch (wanted) {
            case "worldguard" -> List.of(new WorldGuardHook()); case "towny" -> List.of(new TownyHook());
            case "griefprevention" -> List.of(new GriefPreventionHook()); case "lands" -> List.of(new LandsHook());
            case "protectionstones" -> List.of(new ProtectionStonesHook()); case "griefdefender" -> List.of(new GriefDefenderHook());
            case "ultimateclaims" -> List.of(new UltimateClaimsHook());
            default -> List.of(new WorldGuardHook(), new TownyHook(), new GriefPreventionHook(), new LandsHook(), new ProtectionStonesHook(), new GriefDefenderHook(), new UltimateClaimsHook());
        };
        return firstAvailable(hooks);
    }

    private PriceHook selectPrice() {
        com.lbfarmer.config.ItemConfig ic = itemConfig;
        if (ic == null) ic = new com.lbfarmer.config.ItemConfig(new org.bukkit.configuration.file.YamlConfiguration());
        DefaultPriceHook fallback = new DefaultPriceHook(ic, productConfig);
        List<PriceHook> candidates = List.of(
                new ReflectivePriceHook("ShopGUIPlus", "com.brcdev.shopgui.ShopGUIPlus", fallback),
                new ReflectivePriceHook("EconomyShopGUI", "me.gypopo.economyshopgui.EconomyShopGUI", fallback),
                new ReflectivePriceHook("ExcellentShop", "su.nightexpress.nexshop.ShopPlugin", fallback));
        String wanted = config.priceSource();
        if (wanted.equals("default") || wanted.isBlank()) return fallback;
        for (PriceHook hook : candidates)
            if (hook.providerName().equalsIgnoreCase(wanted) || hook.providerName().replace(" ","").equalsIgnoreCase(wanted)) {
                if (hook.isAvailable()) return hook;
                plugin.getLogger().warning("hooks.price-source="+wanted+" is not available; using default prices.");
                return fallback;
            }
        for (PriceHook hook : candidates) if (hook.isAvailable()) return hook;
        return fallback;
    }

    private StackerHook firstAvailableStacker(List<StackerHook> values) {
        for (StackerHook value : values) if (value.isAvailable()) return value;
        return null;
    }
    private <T> T firstAvailableSkyblock(List<T> values) {
        for (T value : values) {
            if (value instanceof SkyblockHook skyblockHook) {
                try {
                    if (skyblockHook.isAvailable()) return value;
                } catch (Exception | LinkageError ignored) { }
            }
        }
        return null;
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
    public Optional<PriceHook> prices() { return Optional.ofNullable(prices); }
    public Optional<StackerHook> stacker() { return Optional.ofNullable(stacker); }
    public PermissionHook permissions() { return permissions == null ? new DefaultPermissionHook() : permissions; }
    public InteractionHook interaction() { return interaction == null ? new NoneInteractionHook() : interaction; }
    @Override public void close() { if (region != null) region.close(); economy=null; region=null; skyblock=null; customItems=null; holograms=null; prices=null; stacker=null; permissions=null; interaction=null; }
    public void shutdown() { close(); }
}
