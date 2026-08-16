package com.lbfarmer.gui;

import com.lbfarmer.api.event.*;
import com.lbfarmer.config.*;
import com.lbfarmer.farmer.*;
import com.lbfarmer.gui.framework.*;
import com.lbfarmer.gui.menus.*;
import com.lbfarmer.hook.HookManager;
import com.lbfarmer.marker.MarkerService;
import com.lbfarmer.module.ModuleManager;
import com.lbfarmer.module.ModuleRegistry;
import com.lbfarmer.module.ModuleRegistry.ModuleDescriptor;
import com.lbfarmer.notify.NotificationService;
import com.lbfarmer.scheduler.SchedulerAdapter;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import java.util.*;

/** Central entry API: opens config-driven menus and executes their guarded actions. */
public final class GuiManager {
    private final JavaPlugin plugin; private final ConfigManager configs; private final FarmerManager farmers; private final FarmerLimitService limits;
    private final HookManager hooks; private final NotificationService notifications; private final SchedulerAdapter scheduler; private final ClickGuard guard;
    private final GuiAccess access; private final FarmerTransactions transactions; private final ModuleRegistry modules; private final ModuleManager moduleManager; private final MarkerService markers; private final ConfigGuiFactory factory;

    public GuiManager(JavaPlugin plugin,ConfigManager configs,FarmerManager farmers,FarmerLimitService limits,HookManager hooks,NotificationService notifications,SchedulerAdapter scheduler,ClickGuard guard,ModuleRegistry modules,ModuleManager moduleManager,MarkerService markers){
        this.plugin=Objects.requireNonNull(plugin);this.configs=Objects.requireNonNull(configs);this.farmers=Objects.requireNonNull(farmers);this.limits=Objects.requireNonNull(limits);
        this.hooks=Objects.requireNonNull(hooks);this.notifications=Objects.requireNonNull(notifications);this.scheduler=Objects.requireNonNull(scheduler);this.guard=Objects.requireNonNull(guard);
        this.modules=Objects.requireNonNull(modules);this.moduleManager=Objects.requireNonNull(moduleManager);this.markers=Objects.requireNonNull(markers);
        this.access=new GuiAccess(farmers,hooks);
        this.transactions=new FarmerTransactions(farmers,configs.levels(),hooks.economy(),guard,configs.items(),configs.main());
        this.factory=new ConfigGuiFactory(plugin);
    }

    public GuiAccess access(){return access;} public LevelsConfig levels(){return configs.levels();} public FarmerManager farmers(){return farmers;} public ClickGuard guard(){return guard;} public FarmerLimitService limits(){return limits;} public ModuleRegistry modules(){return modules;}
    public String name(UUID id){String n=Bukkit.getOfflinePlayer(id).getName();return n==null?id.toString().substring(0,8):n;}
    private void feedback(Player p,String message){notifications.message(p,message);}
    private void open(Player player,GuiHolder holder,GuiBuilder builder){var inv=builder.filler(fillerItem()).build(holder);scheduler.runFor(player,()->player.openInventory(inv));}
    private ItemStack fillerItem(){ItemStack item=new ItemStack(Material.GRAY_STAINED_GLASS_PANE);ItemMeta meta=item.getItemMeta();if(meta!=null){meta.displayName(net.kyori.adventure.text.Component.space());item.setItemMeta(meta);}return item;}

    /* ---------- Main menu ---------- */
    public void openMain(Player player,Farmer farmer){if(!access.canOpen(player,farmer,FarmerRole.MEMBER)){feedback(player,configs.lang().get("gui.access-revoked"));return;}MainFarmerGui holder=new MainFarmerGui(this,player,farmer);GuiConfig config=configs.gui("main-gui");open(player,holder,factory.builder(config,holder,holder.placeholders(),Map.of("manage",e->openManage(player,farmer,false),"users",e->openUsers(player,farmer,0),"modules",e->openModules(player,farmer),"toggle",e->toggleCollecting(player,farmer),"sell",e->doSell(player,farmer),"close",e->player.closeInventory())));}
    public void runMain(Player player,Farmer farmer,int slot){openMain(player,farmer);}
    private void toggleCollecting(Player player,Farmer farmer){Farmer f=access.current(farmer);if(f==null||!access.canOpen(player,farmer,FarmerRole.MEMBER)){feedback(player,configs.lang().get("gui.access-revoked"));player.closeInventory();return;}f.setCollecting(!f.isCollecting());Bukkit.getPluginManager().callEvent(new FarmerToggleEvent(f,player,f.isCollecting()));openMain(player,f);}
    private void doSell(Player player,Farmer farmer){if(!access.canOpen(player,farmer,FarmerRole.MEMBER)){feedback(player,configs.lang().get("gui.access-revoked"));return;}FarmerTransactions.Result result=transactions.sell(player,farmer);feedback(player,(result.successful()?"<green>":"<red>")+result.message());openMain(player,access.current(farmer));}

    /* ---------- Buy menu ---------- */
    public void openBuy(Player player){String region=access.regionAt(player);double price=configs.main().purchasePrice();BuyFarmerGui holder=new BuyFarmerGui(this,player,region,price);GuiConfig config=configs.gui("buy-gui");open(player,holder,factory.builder(config,holder,holder.placeholders(),Map.of("confirm",e->runBuy(player,region,price,-1),"cancel",e->player.closeInventory(),"close",e->player.closeInventory())));}
    public void runBuy(Player player,String region,double price,int slot){String world=player.getWorld().getName();if(region==null||region.isBlank()){feedback(player,configs.lang().get("gui.region-required"));player.closeInventory();return;}if(!hooks.region().map(h->h.isAvailable()&&h.canBuild(player.getUniqueId(),player.getLocation())).orElse(false)){feedback(player,configs.lang().get("gui.region-required"));player.closeInventory();return;}if(!limits.canCreate(player.getUniqueId(),world,region)){feedback(player,"<red>You have reached your farmer limit for this area.</red>");player.closeInventory();return;}FarmerTransactions.BuyResult result=transactions.buy(player,region,price);feedback(player,(result.successful()?"<green>":"<red>")+result.message());if(result.successful()&&result.farmer()!=null)markers.create(result.farmer());player.closeInventory();}

    /* ---------- Manage menu ---------- */
    public void openManage(Player player,Farmer farmer,boolean confirmDelete){if(!access.owner(player,farmer)){feedback(player,configs.lang().get("gui.owner-only"));return;}ManageFarmerGui holder=new ManageFarmerGui(this,player,farmer,confirmDelete);GuiConfig config=configs.gui("manage-gui");open(player,holder,factory.builder(config,holder,holder.placeholders(),Map.of("upgrade",e->doUpgrade(player,farmer),"toggle",e->{Farmer f=access.current(farmer);if(f!=null){f.setCollecting(!f.isCollecting());Bukkit.getPluginManager().callEvent(new FarmerToggleEvent(f,player,f.isCollecting()));}openManage(player,f,false);},"delete",e->{if(confirmDelete)doDelete(player,farmer);else openManage(player,farmer,true);},"back",e->openMain(player,farmer),"close",e->player.closeInventory())));}
    public void runManage(Player player,Farmer farmer,boolean confirmDelete,int slot){openManage(player,farmer,confirmDelete);}
    private void doUpgrade(Player player,Farmer farmer){if(!access.owner(player,farmer)){feedback(player,configs.lang().get("gui.owner-only"));return;}FarmerTransactions.Result result=transactions.upgrade(player,farmer);feedback(player,(result.successful()?"<green>":"<red>")+result.message());Farmer current=access.current(farmer);if(current!=null){if(result.successful())markers.update(current);openManage(player,current,false);}}
    private void doDelete(Player player,Farmer farmer){if(!access.owner(player,farmer)){feedback(player,configs.lang().get("gui.owner-only"));return;}Farmer removed=farmers.getFarmer(farmer.getId());farmers.remove(farmer.getId());markers.remove(farmer);if(removed!=null)Bukkit.getPluginManager().callEvent(new FarmerDeleteEvent(removed,player));feedback(player,"<green>Farmer removed.</green>");player.closeInventory();}

    /* ---------- Users menu ---------- */
    public void openUsers(Player player,Farmer farmer,int page){if(!access.canOpen(player,farmer,FarmerRole.MEMBER)){feedback(player,configs.lang().get("gui.access-revoked"));return;}boolean owner=access.owner(player,farmer);UsersGui holder=new UsersGui(this,player,farmer,page);GuiConfig config=configs.gui("users-gui");GuiBuilder builder=factory.builder(config,holder,holder.placeholders(1),Map.of("back",e->openMain(player,farmer),"close",e->player.closeInventory(),"prev",e->openUsers(player,farmer,Math.max(0,holder.page()-1)),"next",e->openUsers(player,farmer,holder.page()+1)));List<Integer> slots=builder.contentSlots(' ');if(slots.isEmpty())for(int r=1;r<config.rows()-1;r++)for(int c=1;c<8;c++)slots.add(r*9+c);int pageSize=Math.max(1,slots.size());List<FarmerUser> members=holder.members();int totalPages=Math.max(1,(members.size()+pageSize-1)/pageSize);int current=Math.min(holder.page(),totalPages-1);for(int i=0;i<slots.size();i++){int index=current*pageSize+i;if(index>=members.size())break;FarmerUser user=members.get(index);builder.slot(slots.get(i),memberIcon(user),e->{if(owner&&!user.playerId().equals(farmer.getOwnerId()))cycleOrRemove(player,farmer,user,e.isRightClick());});}open(player,holder,builder);}
    public void runUsers(Player player,Farmer farmer,int page,int slot){openUsers(player,farmer,page);}
    private void cycleOrRemove(Player player,Farmer farmer,FarmerUser user,boolean remove){Farmer f=access.current(farmer);if(f==null||!f.getOwnerId().equals(player.getUniqueId())){feedback(player,configs.lang().get("gui.owner-only"));return;}if(!guard.allow(player.getUniqueId(),"users-mutate")){return;}try{if(remove){f.removeUser(user.playerId());feedback(player,"<green>Removed "+name(user.playerId())+".</green>");}else{FarmerRole next=user.role()==FarmerRole.MEMBER?FarmerRole.COOP:FarmerRole.MEMBER;f.setUser(user.playerId(),next);feedback(player,"<green>"+name(user.playerId())+" is now "+next+".</green>");}}catch(IllegalArgumentException ex){feedback(player,"<red>"+ex.getMessage()+"</red>");}openUsers(player,f,0);}
    private ItemStack memberIcon(FarmerUser user){ItemStack head=new ItemStack(Material.PLAYER_HEAD);ItemMeta meta=head.getItemMeta();if(meta!=null){meta.displayName(com.lbfarmer.util.MessageUtil.component("<yellow>"+name(user.playerId())+"</yellow>"));meta.lore(List.of(com.lbfarmer.util.MessageUtil.component("<gray>Role: "+user.role()+"</gray>"),com.lbfarmer.util.MessageUtil.component("<gray>Left-click: cycle role, Right-click: remove</gray>")));head.setItemMeta(meta);}return head;}

    /* ---------- Modules menu ---------- */
    public void openModules(Player player,Farmer farmer){if(!access.canOpen(player,farmer,FarmerRole.MEMBER)){feedback(player,configs.lang().get("gui.access-revoked"));return;}boolean owner=access.owner(player,farmer);ModulesGui holder=new ModulesGui(this,player,farmer);GuiConfig config=configs.gui("modules-gui");GuiBuilder builder=factory.builder(config,holder,new HashMap<String,Object>(),Map.of("back",e->openMain(player,farmer),"close",e->player.closeInventory()));int i=0;List<Integer> slots=builder.contentSlots(' ');Farmer current=access.current(farmer);for(ModuleDescriptor descriptor:modules.all()){if(i>=slots.size())break;int slot=slots.get(i++);boolean enabled=current!=null&&current.hasModule(descriptor.id());builder.slot(slot,moduleIcon(descriptor,enabled),e->toggleModule(player,farmer,descriptor,owner));}open(player,holder,builder);}
    public void runModules(Player player,Farmer farmer,int slot){openModules(player,farmer);}
    private void toggleModule(Player player,Farmer farmer,ModuleDescriptor descriptor,boolean owner){Farmer f=access.current(farmer);if(f==null||!owner){feedback(player,configs.lang().get("gui.owner-only"));return;}if(!player.hasPermission(descriptor.permission())){feedback(player,configs.lang().get("general.no-permission"));return;}boolean enabled=!f.hasModule(descriptor.id());com.lbfarmer.module.FarmerModule module=moduleManager.getModule(descriptor.id());if(module!=null)moduleManager.setEnabled(farmers,f,module,enabled);feedback(player,(enabled?"<green>Enabled</green>":"<red>Disabled</red>")+" module "+descriptor.displayName()+".");openModules(player,f);}
    private ItemStack moduleIcon(ModuleDescriptor descriptor,boolean enabled){ItemStack item=new ItemStack(enabled?Material.LIME_DYE:Material.GRAY_DYE);ItemMeta meta=item.getItemMeta();if(meta!=null){meta.displayName(com.lbfarmer.util.MessageUtil.component((enabled?"<green>":"<gray>")+descriptor.displayName()+"</color>"));meta.lore(List.of(com.lbfarmer.util.MessageUtil.component(enabled?"<green>Enabled</green>":"<gray>Click to enable</gray>")));item.setItemMeta(meta);}return item;}
}