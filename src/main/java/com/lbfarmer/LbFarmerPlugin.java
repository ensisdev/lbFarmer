package com.lbfarmer;

import com.lbfarmer.command.FarmerCommand;
import com.lbfarmer.command.LbFarmerTabCompleter;
import com.lbfarmer.command.subcommand.BulkEditSubCommand;
import com.lbfarmer.command.subcommand.ClearPermCacheSubCommand;
import com.lbfarmer.command.subcommand.DeleteAllSubCommand;
import com.lbfarmer.command.subcommand.InteractSubCommand;
import com.lbfarmer.command.subcommand.NearSubCommand;
import com.lbfarmer.command.subcommand.ProductionDebugSubCommand;
import com.lbfarmer.command.subcommand.ReturnSubCommand;
import com.lbfarmer.command.subcommand.SellXpSubCommand;
import com.lbfarmer.command.subcommand.SetOwnerSubCommand;
import com.lbfarmer.command.subcommand.SubCommand;
import com.lbfarmer.config.ConfigManager;
import com.lbfarmer.farmer.FarmerLimitService;
import com.lbfarmer.farmer.FarmerManager;
import com.lbfarmer.farmer.LogService;
import com.lbfarmer.farmer.SellService;
import com.lbfarmer.gui.GuiManager;
import com.lbfarmer.gui.framework.ClickGuard;
import com.lbfarmer.hook.HookManager;
import com.lbfarmer.hook.hologram.TextDisplayHook;
import com.lbfarmer.listener.BlockBreakListener;
import com.lbfarmer.listener.FarmGrowthListener;
import com.lbfarmer.listener.GuiClickListener;
import com.lbfarmer.listener.ItemCollectListener;
import com.lbfarmer.listener.PlayerJoinListener;
import com.lbfarmer.listener.RenamePromptListener;
import com.lbfarmer.listener.SpawnerKillerListener;
import com.lbfarmer.listener.XpCollectListener;
import com.lbfarmer.marker.MarkerService;
import com.lbfarmer.module.ModuleManager;
import com.lbfarmer.module.ModuleRegistry;
import com.lbfarmer.module.ModuleService;
import com.lbfarmer.module.impl.AutoDepositModule;
import com.lbfarmer.module.impl.AutoHarvestModule;
import com.lbfarmer.module.impl.AutoSellModule;
import com.lbfarmer.module.impl.CompactorModule;
import com.lbfarmer.module.impl.MagnetModule;
import com.lbfarmer.module.impl.ProductionModule;
import com.lbfarmer.module.impl.SpawnerKillerModule;
import com.lbfarmer.module.impl.XpCollectorModule;
import com.lbfarmer.notify.NotificationService;
import com.lbfarmer.scheduler.FoliaSchedulerAdapter;
import com.lbfarmer.scheduler.PaperSchedulerAdapter;
import com.lbfarmer.scheduler.SchedulerAdapter;
import com.lbfarmer.storage.DataStore;
import com.lbfarmer.storage.DataStoreFactory;
import com.lbfarmer.storage.SchemaVersion;
import com.lbfarmer.storage.migration.MigrationRegistry;
import com.lbfarmer.storage.migration.PayloadSchemaMigration;
import com.lbfarmer.util.CooldownService;
import com.lbfarmer.util.DebugService;
import com.lbfarmer.util.FarmCache;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bstats.bukkit.Metrics;

import java.util.concurrent.TimeUnit;

/** Main plugin lifecycle and dependency root. */
public final class LbFarmerPlugin extends JavaPlugin {
    private static LbFarmerPlugin instance;
    private ConfigManager configs;
    private HookManager hooks;
    private SchedulerAdapter scheduler;
    private DataStore store;
    private FarmerManager farmers;
    private FarmerLimitService limits;
    private NotificationService notifications;
    private ClickGuard clickGuard;
    private GuiManager gui;
    private SellService sellService;
    private ModuleService moduleService;
    private MarkerService markers;
    private CooldownService cooldowns;
    private DebugService debug;
    private FarmCache farmCache;
    private LogService logs;
    private com.lbfarmer.npc.NpcService npcs;
    private com.lbfarmer.farmer.ProductService productService;
    private com.lbfarmer.farmer.ConversionService conversionService;
    private com.lbfarmer.module.ExternalModuleLoader externalModules;

    @Override
    public void onEnable() {
        instance = this;
        try {
            configs = new ConfigManager(this);
            configs.load();
            hooks = new HookManager(this, configs.main());
            hooks.setCatalog(configs.items(), configs.products());
            hooks.initialize();
            scheduler = FoliaSchedulerAdapter.isFolia() ? new FoliaSchedulerAdapter(this) : new PaperSchedulerAdapter(this);
            store = DataStoreFactory.create(this, configs.main(), configs.levels());
            var migrations = new MigrationRegistry();
            migrations.register(new PayloadSchemaMigration(store));
            migrations.runMigrations(SchemaVersion.INITIAL, SchemaVersion.CURRENT);
            farmers = new FarmerManager(this, store, scheduler);
            farmers.loadAll();
            farmers.startAutosave(configs.main().autosaveIntervalSeconds());
            notifications = new NotificationService(configs.main(), scheduler);
            clickGuard = new ClickGuard();
            limits = new FarmerLimitService(configs.main(), farmers);
            sellService = new SellService(configs.items(), hooks.economy(), configs.main());
            sellService.setProducts(configs.products());
            hooks.prices().ifPresent(sellService::setPrices);
            cooldowns = new CooldownService(getConfigFile());
            debug = new DebugService(getConfigFile(), getLogger());
            farmCache = new FarmCache(
                    configs.moduleRaw("autoharvest").getStringList("items"),
                    configs.moduleRaw("autoharvest").getStringList("piston-check-items"));
            logs = new LogService(configs.main());
            productService = new com.lbfarmer.farmer.ProductService(configs.products(), hooks.economy());
            conversionService = new com.lbfarmer.farmer.ConversionService(
                    configs.conversions(), hooks.economy(), cooldowns);
            ModuleRegistry moduleRegistry = new ModuleRegistry(configs);
            ModuleManager moduleManager = new ModuleManager();
            moduleManager.register(new AutoSellModule());
            moduleManager.register(new AutoHarvestModule());
            moduleManager.register(new SpawnerKillerModule());
            moduleManager.register(new AutoDepositModule());
            moduleManager.register(new CompactorModule());
            moduleManager.register(new MagnetModule());
            moduleManager.register(new XpCollectorModule());
            moduleManager.register(new ProductionModule());
            externalModules = new com.lbfarmer.module.ExternalModuleLoader(
                    new java.io.File(getDataFolder(), "modules"), getLogger());
            for (com.lbfarmer.api.module.LbFarmerModule ext : externalModules.loadAll()) {
                try {
                    moduleManager.register(new com.lbfarmer.module.ExternalModuleAdapter(ext));
                    moduleRegistry.registerExternal(ext.getId(), ext.getDisplayName(),
                            ext.permission(), ext.isEnabledByDefault());
                } catch (Exception | LinkageError e) {
                    getLogger().warning("Skipping external module " + ext.getId() + ": " + e);
                }
            }
            for (var loaded : farmers.snapshot()) moduleManager.applyLoaded(loaded);
            moduleService = new ModuleService(scheduler, farmers, configs, moduleManager, sellService);
            farmers.setRemovalListener(moduleService::clearFarmer);
            moduleService.start();
            markers = new MarkerService(hooks.holograms().orElse(null), scheduler);
            markers.setHologramConfig(configs.holograms());
            hooks.holograms().ifPresent(h -> {
                if (h instanceof TextDisplayHook text) text.applyConfig(configs.holograms());
            });
            markers.refreshAll(farmers.snapshot());
            npcs = new com.lbfarmer.npc.NpcService(scheduler, farmers, configs.appearance());
            npcs.setHook(hooks.interaction());
            npcs.refreshAll(farmers.snapshot());
            RenamePromptListener renamePrompts = new RenamePromptListener(scheduler, notifications, farmers, markers);
            gui = new GuiManager(this, configs, farmers, limits, hooks, notifications, scheduler, clickGuard,
                    moduleRegistry, moduleManager, markers, renamePrompts);
            gui.setNpcService(npcs);
            FarmerCommand command = new FarmerCommand();
            registerExtra(command);
            var cmd = getCommand("lbfarmer");
            if (cmd != null) {
                cmd.setExecutor(command);
                cmd.setTabCompleter(new LbFarmerTabCompleter(command));
            }
            getServer().getPluginManager().registerEvents(new GuiClickListener(clickGuard), this);
            getServer().getPluginManager().registerEvents(renamePrompts, this);
            getServer().getPluginManager().registerEvents(new PlayerJoinListener(clickGuard), this);
            ItemCollectListener collector = new ItemCollectListener(farmers, hooks, configs,
                    farmer -> Math.max(0, configs.main().collectRadius() + (farmer.hasModule("magnet") ? magnetBonus() : 0)),
                    () -> Math.max(0, configs.main().collectRadius() + magnetBonus()));
            collector.setDebug(debug);
            getServer().getPluginManager().registerEvents(collector, this);
            getServer().getPluginManager().registerEvents(new BlockBreakListener(farmers), this);
            SpawnerKillerListener spawnerKiller = new SpawnerKillerListener(farmers, configs.main().collectRadius());
            spawnerKiller.setConfigs(configs);
            spawnerKiller.setHooks(hooks);
            getServer().getPluginManager().registerEvents(spawnerKiller, this);
            getServer().getPluginManager().registerEvents(new com.lbfarmer.listener.VoucherEggListener(this), this);
            getServer().getPluginManager().registerEvents(new FarmGrowthListener(farmers, configs, debug), this);
            getServer().getPluginManager().registerEvents(new XpCollectListener(farmers, configs, hooks, debug), this);
            getServer().getPluginManager().registerEvents(
                    new com.lbfarmer.listener.NpcClickListener(() -> npcs, gui), this);
            registerNpcForwarders();
            getServer().getPluginManager().registerEvents(new com.lbfarmer.util.UpdateChecker(this), this);
            if (getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
                try {
                    new com.lbfarmer.hook.placeholder.LbFarmerExpansion(farmers).register();
                    getLogger().info("Hook placeholder: PlaceholderAPI (lbfarmer expansion)");
                } catch (NoClassDefFoundError e) {
                    getLogger().warning("PlaceholderAPI detected but expansion could not register.");
                }
            }
            getServer().getPluginManager().registerEvents(new Listener() {
                @EventHandler
                public void onChunkLoad(ChunkLoadEvent e) {
                    hooks.holograms().ifPresent(h -> h.onChunkLoad(e.getChunk()));
                }
            }, this);
            if (configs.main().bstatsEnabled() && configs.main().bstatsServiceId() > 0)
                new Metrics(this, configs.main().bstatsServiceId());
            getLogger().info("lbFarmer enabled with " + farmers.snapshot().size() + " farmers and config-driven menus.");
        } catch (Exception e) {
            getLogger().severe("lbFarmer failed to enable: " + e.getMessage());
            getServer().getPluginManager().disablePlugin(this);
        }
    }

    /**
     * Reloads all configuration and re-wires config-bound services.
     * Region/economy provider switches still require a restart.
     */
    public void reloadAll() {
        configs.reload();
        hooks.refreshCatalog(configs.items(), configs.products());
        sellService.setItems(configs.items());
        sellService.setProducts(configs.products());
        hooks.prices().ifPresent(sellService::setPrices);
        markers.setHologramConfig(configs.holograms());
        hooks.holograms().ifPresent(h -> {
            if (h instanceof TextDisplayHook text) text.applyConfig(configs.holograms());
        });
        if (npcs != null) {
            npcs.setAppearance(configs.appearance());
            npcs.setHook(hooks.interaction());
        }
        cooldowns = new CooldownService(getConfigFile());
        debug = new DebugService(getConfigFile(), getLogger());
        farmCache = new FarmCache(
                configs.moduleRaw("autoharvest").getStringList("items"),
                configs.moduleRaw("autoharvest").getStringList("piston-check-items"));
    }

    private void registerExtra(FarmerCommand command) {        for (SubCommand sub : new SubCommand[]{
                new ReturnSubCommand(), new SellXpSubCommand(), new SetOwnerSubCommand(),
                new BulkEditSubCommand(), new NearSubCommand(), new ProductionDebugSubCommand(),
                new ClearPermCacheSubCommand(), new DeleteAllSubCommand(),
                new InteractSubCommand()})
            command.registerExternal(sub);
    }

    /**
     * Forwards provider-native click events (FancyNpcs NpcInteractEvent,
     * Citizens NPCRightClickEvent) to the farmer menu. Registered reflectively
     * so missing providers are simply skipped.
     */
    private void registerNpcForwarders() {
        com.lbfarmer.hook.interaction.ReflectiveEvents.register(this,
                "de.oliver.fancynpcs.api.events.NpcInteractEvent",
                org.bukkit.event.EventPriority.HIGHEST, (listener, event) -> {
                    try {
                        Object npc = com.lbfarmer.hook.ReflectiveAccess.call(event, "getNpc")
                                .orElse(null);
                        Object player = com.lbfarmer.hook.ReflectiveAccess.call(event, "getPlayer")
                                .orElse(null);
                        if (!(player instanceof org.bukkit.entity.Player clicker)) return;
                        java.util.Optional<java.util.UUID> id = java.util.Optional.empty();
                        if (hooks.interaction() instanceof com.lbfarmer.hook.interaction.FancyNpcsHook fancy)
                            id = fancy.farmerIdOfNpc(npc);
                        if (id.isEmpty()) return;
                        com.lbfarmer.farmer.Farmer farmer = farmers.getFarmer(id.get());
                        if (farmer == null) return;
                        try {
                            var setCancelled = event.getClass().getMethod("setCancelled", boolean.class);
                            setCancelled.invoke(event, true);
                        } catch (Exception ignored) { }
                        if (clicker.hasPermission("lbfarmer.bypass")
                                || gui.access().canOpen(clicker, farmer,
                                        com.lbfarmer.farmer.FarmerRole.MEMBER))
                            gui.openMain(clicker, farmer);
                    } catch (Exception | LinkageError ignored) { }
                });
        com.lbfarmer.hook.interaction.ReflectiveEvents.register(this,
                "net.citizensnpcs.api.event.NPCRightClickEvent",
                org.bukkit.event.EventPriority.HIGHEST, (listener, event) -> {
                    try {
                        Object npc = com.lbfarmer.hook.ReflectiveAccess.call(event, "getNPC")
                                .orElse(null);
                        Object player = com.lbfarmer.hook.ReflectiveAccess.call(event, "getClicker")
                                .orElse(null);
                        if (npc == null || !(player instanceof org.bukkit.entity.Player clicker)) return;
                        Object data = com.lbfarmer.hook.ReflectiveAccess.call(npc, "data").orElse(null);
                        if (data == null) return;
                        Object raw = com.lbfarmer.hook.ReflectiveAccess.call(data, "get",
                                "farmer-id").orElse(null);
                        if (raw == null) return;
                        com.lbfarmer.farmer.Farmer farmer;
                        try {
                            farmer = farmers.getFarmer(java.util.UUID.fromString(String.valueOf(raw)));
                        } catch (IllegalArgumentException e) {
                            return;
                        }
                        if (farmer == null) return;
                        try {
                            var setCancelled = event.getClass().getMethod("setCancelled", boolean.class);
                            setCancelled.invoke(event, true);
                        } catch (Exception ignored) { }
                        if (clicker.hasPermission("lbfarmer.bypass")
                                || gui.access().canOpen(clicker, farmer,
                                        com.lbfarmer.farmer.FarmerRole.MEMBER))
                            gui.openMain(clicker, farmer);
                    } catch (Exception | LinkageError ignored) { }
                });
    }

    private org.bukkit.configuration.file.FileConfiguration getConfigFile() {
        try {
            return configs.rawResource("config.yml");
        } catch (Exception e) {
            return new org.bukkit.configuration.file.YamlConfiguration();
        }
    }

    @Override
    public void onDisable() {
        org.bukkit.Bukkit.getOnlinePlayers().forEach(p -> {
            if (p.getOpenInventory().getTopInventory().getHolder() instanceof com.lbfarmer.gui.framework.GuiHolder)
                p.closeInventory();
        });
        if (moduleService != null) moduleService.close();
        if (externalModules != null) externalModules.close();
        if (markers != null) markers.close();
        if (npcs != null) npcs.close();
        if (farmers != null) farmers.flushBlocking(10, TimeUnit.SECONDS);
        if (store != null) store.close();
        if (hooks != null) hooks.close();
        if (scheduler != null) scheduler.close();
        if (clickGuard != null) clickGuard.close();
        gui = null;
        clickGuard = null;
        notifications = null;
        markers = null;
        npcs = null;
        moduleService = null;
        sellService = null;
        farmers = null;
        store = null;
        hooks = null;
        scheduler = null;
        configs = null;
        cooldowns = null;
        debug = null;
        farmCache = null;
        logs = null;
        productService = null;
        conversionService = null;
        externalModules = null;
        instance = null;
    }

    public static LbFarmerPlugin getInstance() { return instance; }
    public ConfigManager configs() { return configs; }
    public HookManager hooks() { return hooks; }
    public FarmerManager farmers() { return farmers; }
    public FarmerLimitService limits() { return limits; }
    public MarkerService markers() { return markers; }
    public com.lbfarmer.npc.NpcService npcs() { return npcs; }
    public NotificationService notifications() { return notifications; }
    public GuiManager gui() { return gui; }
    public ClickGuard clickGuard() { return clickGuard; }
    public SellService sellService() { return sellService; }
    public com.lbfarmer.farmer.ProductService productService() { return productService; }
    public com.lbfarmer.farmer.ConversionService conversionService() { return conversionService; }
    public ModuleService moduleService() { return moduleService; }
    public CooldownService cooldowns() { return cooldowns; }
    public DebugService debug() { return debug; }
    public FarmCache farmCache() { return farmCache; }
    public LogService logService() { return logs; }

    /** Bonus collect radius granted by the Magnet module, or 0 when unavailable. Computed once and cached; error fallback is not cached. */
    private volatile int magnetBonusCache = -1;

    private int magnetBonus() {
        if (magnetBonusCache >= 0) return magnetBonusCache;
        try {
            int bonus = Math.max(0, configs.moduleRaw("magnet").getInt("bonus-radius", 0));
            magnetBonusCache = bonus;
            return bonus;
        } catch (Exception e) {
            return 0;
        }
    }
}
