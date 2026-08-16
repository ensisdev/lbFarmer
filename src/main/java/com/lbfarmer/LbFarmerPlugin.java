package com.lbfarmer;

import com.lbfarmer.command.FarmerCommand;
import com.lbfarmer.command.LbFarmerTabCompleter;
import com.lbfarmer.config.ConfigManager;
import com.lbfarmer.farmer.FarmerLimitService;
import com.lbfarmer.farmer.FarmerManager;
import com.lbfarmer.farmer.SellService;
import com.lbfarmer.gui.GuiManager;
import com.lbfarmer.gui.framework.ClickGuard;
import com.lbfarmer.listener.BlockBreakListener;
import com.lbfarmer.listener.GuiClickListener;
import com.lbfarmer.listener.ItemCollectListener;
import com.lbfarmer.listener.PlayerJoinListener;
import com.lbfarmer.listener.SpawnerKillerListener;
import com.lbfarmer.marker.MarkerService;
import com.lbfarmer.module.ModuleManager;
import com.lbfarmer.module.ModuleRegistry;
import com.lbfarmer.module.ModuleService;
import com.lbfarmer.module.impl.AutoHarvestModule;
import com.lbfarmer.module.impl.AutoSellModule;
import com.lbfarmer.module.impl.SpawnerKillerModule;
import com.lbfarmer.notify.NotificationService;
import com.lbfarmer.hook.HookManager;
import com.lbfarmer.scheduler.*;
import com.lbfarmer.storage.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bstats.bukkit.Metrics;
import java.util.concurrent.TimeUnit;

/** Main plugin lifecycle and dependency root. */
public final class LbFarmerPlugin extends JavaPlugin {
    private static LbFarmerPlugin instance; private ConfigManager configs; private HookManager hooks; private SchedulerAdapter scheduler; private DataStore store; private FarmerManager farmers; private NotificationService notifications; private ClickGuard clickGuard; private GuiManager gui; private ModuleService moduleService; private MarkerService markers;
    @Override public void onEnable(){instance=this;try{configs=new ConfigManager(this);configs.load();hooks=new HookManager(this,configs.main());hooks.initialize();scheduler=FoliaSchedulerAdapter.isFolia()?new FoliaSchedulerAdapter(this):new PaperSchedulerAdapter(this);store=DataStoreFactory.create(this,configs.main(),configs.levels());farmers=new FarmerManager(this,store,scheduler);farmers.loadAll();farmers.startAutosave(configs.main().autosaveIntervalSeconds());notifications=new NotificationService(configs.main(),scheduler);clickGuard=new ClickGuard();FarmerLimitService limits=new FarmerLimitService(configs.main(),farmers);SellService sellService=new SellService(configs.items(),hooks.economy(),configs.main());ModuleRegistry moduleRegistry=new ModuleRegistry(configs);ModuleManager moduleManager=new ModuleManager();moduleManager.register(new AutoSellModule());moduleManager.register(new AutoHarvestModule());moduleManager.register(new SpawnerKillerModule());for(var loaded:farmers.snapshot())moduleManager.applyLoaded(loaded);moduleService=new ModuleService(scheduler,farmers,configs,moduleManager,sellService);moduleService.start();markers=new MarkerService(hooks.holograms().orElse(null),scheduler);markers.refreshAll(farmers.snapshot());gui=new GuiManager(this,configs,farmers,limits,hooks,notifications,scheduler,clickGuard,moduleRegistry,moduleManager,markers);FarmerCommand command=new FarmerCommand();var cmd=getCommand("lbfarmer");if(cmd!=null){cmd.setExecutor(command);cmd.setTabCompleter(new LbFarmerTabCompleter(command));}getServer().getPluginManager().registerEvents(new GuiClickListener(clickGuard),this);getServer().getPluginManager().registerEvents(new PlayerJoinListener(clickGuard),this);getServer().getPluginManager().registerEvents(new ItemCollectListener(farmers,hooks,configs),this);getServer().getPluginManager().registerEvents(new BlockBreakListener(farmers),this);getServer().getPluginManager().registerEvents(new SpawnerKillerListener(farmers,configs.main().collectRadius()),this);getServer().getPluginManager().registerEvents(new Listener(){@EventHandler public void onChunkLoad(ChunkLoadEvent e){hooks.holograms().ifPresent(h->h.onChunkLoad(e.getChunk()));}},this);if(configs.main().bstatsEnabled()&&configs.main().bstatsServiceId()>0)new Metrics(this,configs.main().bstatsServiceId());getLogger().info("lbFarmer enabled with "+farmers.snapshot().size()+" farmers and config-driven menus.");}catch(Exception e){getLogger().severe("lbFarmer failed to enable: "+e.getMessage());getServer().getPluginManager().disablePlugin(this);}}
    @Override public void onDisable(){org.bukkit.Bukkit.getOnlinePlayers().forEach(p->{if(p.getOpenInventory().getTopInventory().getHolder() instanceof com.lbfarmer.gui.framework.GuiHolder)p.closeInventory();});if(moduleService!=null)moduleService.close();if(markers!=null)markers.close();if(farmers!=null)farmers.flushBlocking(10,TimeUnit.SECONDS);if(store!=null)store.close();if(hooks!=null)hooks.close();if(scheduler!=null)scheduler.close();if(clickGuard!=null)clickGuard.close();gui=null;clickGuard=null;notifications=null;markers=null;moduleService=null;farmers=null;store=null;hooks=null;scheduler=null;configs=null;instance=null;}
    public static LbFarmerPlugin getInstance(){return instance;} public ConfigManager configs(){return configs;} public HookManager hooks(){return hooks;} public FarmerManager farmers(){return farmers;} public NotificationService notifications(){return notifications;} public GuiManager gui(){return gui;} public ClickGuard clickGuard(){return clickGuard;}
}