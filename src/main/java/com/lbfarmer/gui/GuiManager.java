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
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.plugin.java.JavaPlugin;
import java.util.*;

/** Central entry API: opens config-driven menus and executes their guarded actions. */
public final class GuiManager {
    private final JavaPlugin plugin; private final ConfigManager configs; private final FarmerManager farmers; private final FarmerLimitService limits;
    private final HookManager hooks; private final NotificationService notifications; private final SchedulerAdapter scheduler; private final ClickGuard guard;
    private final GuiAccess access; private final FarmerTransactions transactions; private final ModuleRegistry modules; private final ModuleManager moduleManager; private final MarkerService markers;     private final ConfigGuiFactory factory; private final FarmerStats stats; private final com.lbfarmer.listener.RenamePromptListener renamePrompts;
    private volatile com.lbfarmer.npc.NpcService npcs;

    public GuiManager(JavaPlugin plugin,ConfigManager configs,FarmerManager farmers,FarmerLimitService limits,HookManager hooks,NotificationService notifications,SchedulerAdapter scheduler,ClickGuard guard,ModuleRegistry modules,ModuleManager moduleManager,MarkerService markers,com.lbfarmer.listener.RenamePromptListener renamePrompts){
        this.plugin=Objects.requireNonNull(plugin);this.configs=Objects.requireNonNull(configs);this.farmers=Objects.requireNonNull(farmers);this.limits=Objects.requireNonNull(limits);
        this.hooks=Objects.requireNonNull(hooks);this.notifications=Objects.requireNonNull(notifications);this.scheduler=Objects.requireNonNull(scheduler);this.guard=Objects.requireNonNull(guard);
        this.modules=Objects.requireNonNull(modules);this.moduleManager=Objects.requireNonNull(moduleManager);this.markers=Objects.requireNonNull(markers);this.renamePrompts=Objects.requireNonNull(renamePrompts);
        this.access=new GuiAccess(farmers,hooks);
        this.transactions=new FarmerTransactions(farmers,configs.levels(),hooks.economy(),guard,configs.items(),configs.main(),hooks.region().orElse(null),markers);
        this.factory=new ConfigGuiFactory(plugin);
        this.stats=new FarmerStats(farmers);
    }

    public GuiAccess access(){return access;} public LevelsConfig levels(){return configs.levels();} public FarmerManager farmers(){return farmers;} public ClickGuard guard(){return guard;} public FarmerLimitService limits(){return limits;} public ModuleRegistry modules(){return modules;}
    public void setNpcService(com.lbfarmer.npc.NpcService npcs){this.npcs=npcs;transactions.setNpcService(npcs);}
    private void visualCreate(Farmer farmer){markers.create(farmer);com.lbfarmer.npc.NpcService n=npcs;if(n!=null)n.create(farmer);}
    private void visualUpdate(Farmer farmer){if(farmer==null)return;markers.update(farmer);com.lbfarmer.npc.NpcService n=npcs;if(n!=null)n.update(farmer);}
    private void visualRemove(Farmer farmer){if(farmer==null)return;markers.remove(farmer);com.lbfarmer.npc.NpcService n=npcs;if(n!=null)n.remove(farmer);}
    public String name(UUID id){String n=Bukkit.getOfflinePlayer(id).getName();return n==null?id.toString().substring(0,8):n;}
    private void feedback(Player p,String message){notifications.message(p,message);}
    private void feedback(Player p,String template,Map<String,?> values){notifications.chat(p,com.lbfarmer.util.MessageUtil.prefixed(template,values));}
    private void open(Player player,GuiHolder holder,GuiBuilder builder){var inv=builder.filler(fillerItem()).build(holder);scheduler.runFor(player,()->player.openInventory(inv));}
    private ItemStack fillerItem(){ItemStack item=new ItemStack(Material.GRAY_STAINED_GLASS_PANE);ItemMeta meta=item.getItemMeta();if(meta!=null){meta.displayName(net.kyori.adventure.text.Component.space());item.setItemMeta(meta);}return item;}

    /* ---------- Main menu ---------- */
    public void openMain(Player player,Farmer farmer){if(!access.canOpen(player,farmer,FarmerRole.MEMBER)){feedback(player,configs.lang().get("gui.access-revoked"));return;}Bukkit.getPluginManager().callEvent(new com.lbfarmer.api.event.FarmerGuiOpenEvent(farmer,player,"main"));MainFarmerGui holder=new MainFarmerGui(this,player,farmer);GuiConfig config=configs.gui("main-gui");Map<String,java.util.function.Consumer<InventoryClickEvent>> actions=new LinkedHashMap<>();actions.put("manage",e->openManage(player,farmer,false));actions.put("users",e->openUsers(player,farmer,0));actions.put("modules",e->openModules(player,farmer));actions.put("stats",e->openStats(player,farmer));actions.put("production",e->openProduction(player,farmer));actions.put("logs",e->openLogs(player,farmer,0));actions.put("permissions",e->openPermissions(player,farmer));actions.put("sellxp",e->doSellXp(player,farmer));actions.put("toggle",e->toggleCollecting(player,farmer));actions.put("sell",e->doSell(player,farmer));actions.put("close",e->player.closeInventory());open(player,holder,factory.builder(config,holder,holder.placeholders(),actions));}
    public void runMain(Player player,Farmer farmer,int slot){switch(actionAt(configs.gui("main-gui"),slot)){case "manage"->openManage(player,farmer,false);case "users"->openUsers(player,farmer,0);case "modules"->openModules(player,farmer);case "stats"->openStats(player,farmer);case "production"->openProduction(player,farmer);case "logs"->openLogs(player,farmer,0);case "permissions"->openPermissions(player,farmer);case "sellxp"->doSellXp(player,farmer);case "toggle"->toggleCollecting(player,farmer);case "sell"->doSell(player,farmer);case "close"->player.closeInventory();default->{}}}
    private void toggleCollecting(Player player,Farmer farmer){Farmer f=access.current(farmer);if(f==null||!access.canOpen(player,farmer,FarmerRole.MEMBER)){feedback(player,configs.lang().get("gui.access-revoked"));player.closeInventory();return;}f.setCollecting(!f.isCollecting());Bukkit.getPluginManager().callEvent(new FarmerToggleEvent(f,player,f.isCollecting()));openMain(player,f);}
    private void doSell(Player player,Farmer farmer){if(!access.canOpen(player,farmer,FarmerRole.MEMBER)){feedback(player,configs.lang().get("gui.access-revoked"));return;}FarmerTransactions.Result result=transactions.sell(player,farmer);feedback(player,(result.successful()?"<green>":"<red>")+result.message());openMain(player,access.current(farmer));}
    public void openStats(Player player,Farmer farmer){if(!access.canOpen(player,farmer,FarmerRole.MEMBER)){feedback(player,configs.lang().get("gui.access-revoked"));return;}StatsGui holder=new StatsGui(this,player,farmer);GuiConfig config=configs.gui("stats-gui");open(player,holder,factory.builder(config,holder,holder.placeholders(),Map.of("back",e->openMain(player,farmer),"close",e->player.closeInventory())));}
    public void openProduction(Player player,Farmer farmer){if(!access.canOpen(player,farmer,FarmerRole.MEMBER)){feedback(player,configs.lang().get("gui.access-revoked"));return;}Farmer current=access.current(farmer);if(current!=null){boolean empty;synchronized(current){empty=current.production().isEmpty();}if(empty)feedback(player,configs.lang().get("gui.production.empty"));}ProductionGui holder=new ProductionGui(this,player,farmer);GuiConfig config=configs.gui("production-gui");open(player,holder,factory.builder(config,holder,holder.placeholders(),Map.of("back",e->openMain(player,farmer),"close",e->player.closeInventory())));}

    /* ---------- Buy menu ---------- */
    public void openBuy(Player player){String region=access.regionAt(player);double price=configs.main().purchasePrice();BuyFarmerGui holder=new BuyFarmerGui(this,player,region,price);GuiConfig config=configs.gui("buy-gui");open(player,holder,factory.builder(config,holder,holder.placeholders(),Map.of("confirm",e->runBuy(player,region,price,-1),"cancel",e->player.closeInventory(),"close",e->player.closeInventory())));}
    public void runBuy(Player player,String region,double price,int slot){String world=player.getWorld().getName();if(region==null||region.isBlank()){feedback(player,configs.lang().get("gui.region-required"));player.closeInventory();return;}if(!hooks.region().map(h->h.isAvailable()&&h.canBuild(player.getUniqueId(),player.getLocation())).orElse(false)){feedback(player,configs.lang().get("gui.region-required"));player.closeInventory();return;}if(!limits.canCreate(player.getUniqueId(),world,region)){feedback(player,"<red>You have reached your farmer limit for this area.</red>");player.closeInventory();return;}FarmerTransactions.BuyResult result=transactions.buy(player,region,price);feedback(player,(result.successful()?"<green>":"<red>")+result.message());if(result.successful()&&result.farmer()!=null)visualCreate(result.farmer());player.closeInventory();}

    /* ---------- Manage menu ---------- */
    public void openManage(Player player,Farmer farmer,boolean confirmDelete){if(!access.owner(player,farmer)){feedback(player,configs.lang().get("gui.owner-only"));return;}ManageFarmerGui holder=new ManageFarmerGui(this,player,farmer,confirmDelete);GuiConfig config=configs.gui("manage-gui");open(player,holder,factory.builder(config,holder,holder.placeholders(),Map.of("upgrade",e->doUpgrade(player,farmer),"appearance",e->openAppearance(player,farmer),"toggle",e->{Farmer f=access.current(farmer);if(f!=null){f.setCollecting(!f.isCollecting());Bukkit.getPluginManager().callEvent(new FarmerToggleEvent(f,player,f.isCollecting()));}openManage(player,f,false);},"rename",e->runRename(player,farmer),"relocate",e->runRelocate(player,farmer),"products",e->openProduct(player,farmer,0),"conversions",e->openConversions(player,farmer),"delete",e->{if(confirmDelete)doDelete(player,farmer);else openManage(player,farmer,true);},"back",e->openMain(player,farmer),"close",e->player.closeInventory())));}
    public void runManage(Player player,Farmer farmer,boolean confirmDelete,int slot){String action=actionAt(configs.gui("manage-gui"),slot);switch(action){case "upgrade"->doUpgrade(player,farmer);case "appearance"->openAppearance(player,farmer);case "products"->openProduct(player,farmer,0);case "conversions"->openConversions(player,farmer);case "toggle"->doToggle(player,farmer);case "rename"->runRename(player,farmer);case "relocate"->runRelocate(player,farmer);case "delete"->{if(confirmDelete)doDelete(player,farmer);else openManage(player,farmer,true);}case "back"->openMain(player,farmer);default->player.closeInventory();}}
    private void doToggle(Player player,Farmer farmer){Farmer f=access.current(farmer);if(f==null||!access.canOpen(player,farmer,FarmerRole.MEMBER)){feedback(player,configs.lang().get("gui.access-revoked"));player.closeInventory();return;}f.setCollecting(!f.isCollecting());Bukkit.getPluginManager().callEvent(new FarmerToggleEvent(f,player,f.isCollecting()));openManage(player,f,false);}
    public void runRename(Player player,Farmer farmer){if(!access.owner(player,farmer)){feedback(player,configs.lang().get("gui.owner-only"));return;}player.closeInventory();renamePrompts.prompt(player,farmer.getId(),30L);}
    public void runRelocate(Player player,Farmer farmer){if(!access.owner(player,farmer)){feedback(player,configs.lang().get("gui.owner-only"));return;}String region=access.regionAt(player);if(region==null||region.isBlank()){feedback(player,configs.lang().get("gui.region-required"));return;}if(!hooks.region().map(h->h.isAvailable()&&h.canBuild(player.getUniqueId(),player.getLocation())).orElse(false)){feedback(player,configs.lang().get("gui.region-required"));return;}boolean same=region.equalsIgnoreCase(farmer.getRegionId())&&player.getWorld().getName().equalsIgnoreCase(farmer.getWorldName());if(!same&&!limits.canCreate(player.getUniqueId(),player.getWorld().getName(),region)){feedback(player,"<red>You have reached your farmer limit for this area.</red>");return;}openRelocate(player,farmer,region);}
    public void openRelocate(Player player,Farmer farmer,String region){GuiConfig config=configs.gui("relocate-gui");org.bukkit.Location location=player.getLocation();String displayName=farmer.getName().isBlank()?name(farmer.getOwnerId()):farmer.getName();Map<String,Object> values=new HashMap<>();values.put("farmerName",displayName);values.put("region",region);values.put("x",location.getBlockX());values.put("y",location.getBlockY());values.put("z",location.getBlockZ());RelocateGui holder=new RelocateGui(this,farmer);open(player,holder,factory.builder(config,holder,values,Map.of("confirm",e->doRelocateConfirm(player,farmer),"cancel",e->player.closeInventory(),"close",e->player.closeInventory())));}
    public void runRelocateConfirm(Player player,Farmer farmer,int slot){String action=actionAt(configs.gui("relocate-gui"),slot);if(action.equals("confirm"))doRelocateConfirm(player,farmer);else player.closeInventory();}
    private void doRelocateConfirm(Player player,Farmer farmer){FarmerTransactions.Result result=transactions.relocate(player,farmer);feedback(player,(result.successful()?"<green>":"<red>")+result.message());if(result.successful())player.closeInventory();}
    private String actionAt(GuiConfig config,int slot){if(slot<0||slot>=config.rows()*9)return "none";char symbol=config.layout().get(slot/9).charAt(slot%9);GuiConfig.Item item=config.items().get(symbol);return item==null?"none":item.action();}
    private void doUpgrade(Player player,Farmer farmer){if(!access.owner(player,farmer)){feedback(player,configs.lang().get("gui.owner-only"));return;}FarmerTransactions.Result result=transactions.upgrade(player,farmer);feedback(player,(result.successful()?"<green>":"<red>")+result.message());Farmer current=access.current(farmer);if(current!=null){if(result.successful())visualUpdate(current);openManage(player,current,false);}}
    private void doDelete(Player player,Farmer farmer){if(!access.owner(player,farmer)){feedback(player,configs.lang().get("gui.owner-only"));return;}Farmer removed=farmers.getFarmer(farmer.getId());farmers.remove(farmer.getId());visualRemove(farmer);if(removed!=null)Bukkit.getPluginManager().callEvent(new FarmerDeleteEvent(removed,player));feedback(player,"<green>Farmer removed.</green>");player.closeInventory();}

    /* ---------- Users menu ---------- */
    public void openUsers(Player player,Farmer farmer,int page){Farmer current=access.current(farmer);if(current==null||!access.canOpen(player,current,FarmerRole.MEMBER)){feedback(player,configs.lang().get("gui.access-revoked"));return;}FarmerRole viewerRole=current.getOwnerId().equals(player.getUniqueId())?FarmerRole.OWNER:Objects.requireNonNullElse(current.roleOf(player.getUniqueId()),FarmerRole.MEMBER);List<FarmerUser> members=current.getUsers().values().stream().filter(user->viewerRole!=FarmerRole.MEMBER||user.role()!=FarmerRole.COOP).sorted(Comparator.comparingInt((FarmerUser user)->user.role().weight()).reversed().thenComparing(user->name(user.playerId()),String.CASE_INSENSITIVE_ORDER)).toList();GuiConfig config=configs.gui("users-gui");List<Integer> slots=layoutSlots(config);int pageSize=Math.max(1,slots.size());int totalPages=Math.max(1,(members.size()+pageSize-1)/pageSize);int safePage=Math.min(Math.max(0,page),totalPages-1);UsersGui holder=new UsersGui(this,player,current,safePage,members,viewerRole);GuiBuilder builder=factory.builder(config,holder,holder.placeholders(totalPages),Map.of("back",e->openMain(player,current),"close",e->player.closeInventory(),"prev",e->openUsers(player,current,safePage-1),"next",e->openUsers(player,current,safePage+1)));for(int i=0;i<slots.size();i++){int index=safePage*pageSize+i;if(index>=members.size())break;FarmerUser user=members.get(index);builder.slot(slots.get(i),memberIcon(user),event->memberClick(player,current,safePage,user,event));}open(player,holder,builder);}
    public void runUsers(Player player,Farmer farmer,int page,int slot){openUsers(player,farmer,page);}
    private List<Integer> layoutSlots(GuiConfig config){List<Integer> slots=new ArrayList<>();for(int r=0;r<config.layout().size();r++){String row=config.layout().get(r);for(int c=0;c<row.length();c++)if(row.charAt(c)==' ')slots.add(r*9+c);}return slots;}
    private void memberClick(Player player,Farmer farmer,int page,FarmerUser user,InventoryClickEvent event){if(user.role()==FarmerRole.OWNER)return;org.bukkit.event.inventory.ClickType click=event.getClick();String clickType=click==org.bukkit.event.inventory.ClickType.SHIFT_RIGHT?"SHIFT_RIGHT":click==org.bukkit.event.inventory.ClickType.RIGHT?"RIGHT":"LEFT";GuiConfig.Item template=configs.gui("users-gui").template("member");Map<String,String> actions=template==null?Map.of():template.actions();String fallback=switch(clickType){case "RIGHT"->"demote";case "SHIFT_RIGHT"->"kick";default->"promote";};String action=actions.getOrDefault(clickType,fallback);switch(action){case "promote"->promoteMember(player,farmer,page,user);case "demote"->demoteMember(player,farmer,page,user);case "kick"->kickMember(player,farmer,page,user);default->{}}
    }
    private Farmer usersGuard(Player player,Farmer farmer,String permission){Farmer f=access.current(farmer);if(f==null){feedback(player,configs.lang().get("gui.access-revoked"));return null;}if(!access.owner(player,f)){feedback(player,configs.lang().get("gui.owner-only"));return null;}if(!player.hasPermission(permission)){feedback(player,configs.lang().get("general.no-permission"));return null;}if(!guard.allow(player.getUniqueId(),"users-mutate"))return null;return f;}
    private void promoteMember(Player player,Farmer farmer,int page,FarmerUser user){Farmer f=usersGuard(player,farmer,"lbfarmer.role.promote");if(f==null)return;FarmerRole currentRole=f.roleOf(user.playerId());if(currentRole==null||currentRole==FarmerRole.OWNER){openUsers(player,f,page);return;}if(currentRole!=FarmerRole.COOP){player.sendMessage(com.lbfarmer.util.MessageUtil.prefixed(configs.lang().get("roles.promote-max"),Map.of("player",name(user.playerId()))));openUsers(player,f,page);return;}FarmerRoleChangeEvent event=new FarmerRoleChangeEvent(f,user.playerId(),currentRole,FarmerRole.MEMBER,player.getUniqueId());Bukkit.getPluginManager().callEvent(event);if(event.isCancelled())return;f.setUser(user.playerId(),FarmerRole.MEMBER);player.sendMessage(com.lbfarmer.util.MessageUtil.prefixed(configs.lang().get("roles.promote-success"),Map.of("player",name(user.playerId()),"role","member")));openUsers(player,f,page);}
    private void demoteMember(Player player,Farmer farmer,int page,FarmerUser user){Farmer f=usersGuard(player,farmer,"lbfarmer.role.demote");if(f==null)return;FarmerRole currentRole=f.roleOf(user.playerId());if(currentRole==null||currentRole==FarmerRole.OWNER){openUsers(player,f,page);return;}if(currentRole!=FarmerRole.MEMBER){player.sendMessage(com.lbfarmer.util.MessageUtil.prefixed(configs.lang().get("roles.demote-min"),Map.of("player",name(user.playerId()))));openUsers(player,f,page);return;}FarmerRoleChangeEvent event=new FarmerRoleChangeEvent(f,user.playerId(),currentRole,FarmerRole.COOP,player.getUniqueId());Bukkit.getPluginManager().callEvent(event);if(event.isCancelled())return;f.setUser(user.playerId(),FarmerRole.COOP);player.sendMessage(com.lbfarmer.util.MessageUtil.prefixed(configs.lang().get("roles.demote-success"),Map.of("player",name(user.playerId()),"role","coop")));openUsers(player,f,page);}
    private void kickMember(Player player,Farmer farmer,int page,FarmerUser user){Farmer f=usersGuard(player,farmer,"lbfarmer.role.kick");if(f==null)return;if(user.playerId().equals(f.getOwnerId())){player.sendMessage(com.lbfarmer.util.MessageUtil.prefixed(configs.lang().get("roles.kick-owner"),Map.of("player",name(user.playerId()))));openUsers(player,f,page);return;}if(user.playerId().equals(player.getUniqueId())){player.sendMessage(com.lbfarmer.util.MessageUtil.prefixed(configs.lang().get("roles.kick-self"),Map.of()));openUsers(player,f,page);return;}f.removeUser(user.playerId());player.sendMessage(com.lbfarmer.util.MessageUtil.prefixed(configs.lang().get("roles.kick-success"),Map.of("player",name(user.playerId()))));openUsers(player,f,page);}
    private ItemStack memberIcon(FarmerUser user){GuiConfig.Item template=configs.gui("users-gui").template("member");Map<String,Object> values=new HashMap<>();values.put("player",name(user.playerId()));values.put("role",user.role().name().toLowerCase(Locale.ROOT));Material material=template==null?null:Material.matchMaterial(template.material());if(material==null||!material.isItem())material=Material.PLAYER_HEAD;ItemStack stack=new ItemStack(material);ItemMeta meta=stack.getItemMeta();if(meta!=null){meta.displayName(com.lbfarmer.util.MessageUtil.component(template==null?"<white>{player}</white>":template.name().replace("%player%","{player}").replace("%role%","{role}"),values));if(template!=null&&!template.lore().isEmpty()){List<net.kyori.adventure.text.Component> lore=new ArrayList<>();for(String line:template.lore())lore.add(com.lbfarmer.util.MessageUtil.component(line.replace("%player%","{player}").replace("%role%","{role}"),values));meta.lore(lore);}if(stack.getType()==Material.PLAYER_HEAD&&meta instanceof SkullMeta skull)skull.setOwningPlayer(Bukkit.getOfflinePlayer(user.playerId()));stack.setItemMeta(meta);}return stack;}

    /* ---------- Modules menu ---------- */
    public void openModules(Player player,Farmer farmer){if(!access.canOpen(player,farmer,FarmerRole.MEMBER)){feedback(player,configs.lang().get("gui.access-revoked"));return;}boolean owner=access.owner(player,farmer);ModulesGui holder=new ModulesGui(this,player,farmer);GuiConfig config=configs.gui("modules-gui");GuiBuilder builder=factory.builder(config,holder,new HashMap<String,Object>(),Map.of("back",e->openMain(player,farmer),"close",e->player.closeInventory()));int i=0;List<Integer> slots=builder.contentSlots(' ');Farmer current=access.current(farmer);for(ModuleDescriptor descriptor:modules.all()){if(i>=slots.size())break;int slot=slots.get(i++);boolean enabled=current!=null&&current.hasModule(descriptor.id());builder.slot(slot,moduleIcon(descriptor,enabled),e->toggleModule(player,farmer,descriptor,owner));}open(player,holder,builder);}
    public void runModules(Player player,Farmer farmer,int slot){openModules(player,farmer);}
    private void toggleModule(Player player,Farmer farmer,ModuleDescriptor descriptor,boolean owner){Farmer f=access.current(farmer);if(f==null||!owner){feedback(player,configs.lang().get("gui.owner-only"));return;}if(!player.hasPermission(descriptor.permission())){feedback(player,configs.lang().get("general.no-permission"));return;}boolean enabled=!f.hasModule(descriptor.id());com.lbfarmer.module.FarmerModule module=moduleManager.getModule(descriptor.id());if(module!=null)moduleManager.setEnabled(farmers,f,module,enabled);feedback(player,(enabled?"<green>Enabled</green>":"<red>Disabled</red>")+" module "+descriptor.displayName()+".");openModules(player,f);}
    private ItemStack moduleIcon(ModuleDescriptor descriptor,boolean enabled){ItemStack item=new ItemStack(enabled?Material.LIME_DYE:Material.GRAY_DYE);ItemMeta meta=item.getItemMeta();if(meta!=null){meta.displayName(com.lbfarmer.util.MessageUtil.component((enabled?"<green>":"<gray>")+descriptor.displayName()+"</color>"));meta.lore(List.of(com.lbfarmer.util.MessageUtil.component(enabled?"<green>Enabled</green>":"<gray>Click to enable</gray>")));item.setItemMeta(meta);}return item;}

    /* ---------- Top menu ---------- */
    public void openTop(Player player){TopGui holder=new TopGui(player,stats,10);GuiConfig config=configs.gui("top-gui");GuiBuilder builder=factory.builder(config,holder,holder.placeholders(),Map.of("close",e->player.closeInventory()));List<Farmer> top=holder.top();char[] podium={'G','E','D'};for(int rank=1;rank<=3&&rank<=top.size();rank++){List<Integer> slots=builder.contentSlots(podium[rank-1]);if(!slots.isEmpty())builder.slot(slots.get(0),podiumIcon(rank,top.get(rank-1)),e->{});}List<Integer> list=builder.contentSlots(' ');for(int i=3;i<top.size()&&i-3<list.size();i++)builder.slot(list.get(i-3),entryIcon(i+1,top.get(i)),e->{});open(player,holder,builder);}
    private ItemStack podiumIcon(int rank,Farmer farmer){Material material=rank==1?Material.GOLD_BLOCK:rank==2?Material.EMERALD_BLOCK:Material.DIAMOND_BLOCK;String displayName=rank==1?"<gradient:#ffd700:#ffaa00>#1 "+topName(farmer)+"</gradient>":rank==2?"<green>#2 "+topName(farmer)+"</green>":"<aqua>#3 "+topName(farmer)+"</aqua>";ItemStack item=new ItemStack(material);ItemMeta meta=item.getItemMeta();if(meta!=null){meta.displayName(com.lbfarmer.util.MessageUtil.component(displayName));meta.lore(List.of(com.lbfarmer.util.MessageUtil.component("<gray>Earned: <white>"+money(farmer.getTotalEarned())+"</white></gray>"),com.lbfarmer.util.MessageUtil.component("<gray>Sold items: <white>"+String.format(Locale.ROOT,"%,d",farmer.getItemsSold())+"</white></gray>"),com.lbfarmer.util.MessageUtil.component("<dark_gray>Level "+farmer.getLevel().level()+"</dark_gray>")));item.setItemMeta(meta);}return item;}
    private ItemStack entryIcon(int rank,Farmer farmer){ItemStack head=new ItemStack(Material.PLAYER_HEAD);ItemMeta meta=head.getItemMeta();if(meta!=null){meta.displayName(com.lbfarmer.util.MessageUtil.component("<yellow>#"+rank+" "+topName(farmer)+"</yellow>"));meta.lore(List.of(com.lbfarmer.util.MessageUtil.component("<gray>Earned: <white>"+money(farmer.getTotalEarned())+"</white></gray>"),com.lbfarmer.util.MessageUtil.component("<gray>Sold items: <white>"+String.format(Locale.ROOT,"%,d",farmer.getItemsSold())+"</white></gray>")));head.setItemMeta(meta);}return head;}
    private String topName(Farmer farmer){String custom=farmer.getName();return custom.isBlank()?name(farmer.getOwnerId()):custom;}
    private static String money(double value){return String.format(Locale.ROOT,"%,.2f",value);}

    /* ---------- Admin menu ---------- */
    public void openAdmin(Player player,int page){if(!player.hasPermission("lbfarmer.admin.gui")){feedback(player,configs.lang().get("general.no-permission"));return;}openAdmin(player,page,null);}
    public void openAdmin(Player player,int page,UUID confirmId){List<Farmer> all=new ArrayList<>(farmers.snapshot());all.sort(Comparator.comparing(Farmer::getCreatedAt).thenComparing(Farmer::getId));GuiConfig config=configs.gui("admin-gui");int pageSize=0;for(String row:config.layout())for(char symbol:row.toCharArray())if(symbol==' ')pageSize++;if(pageSize==0)pageSize=27;int totalPages=Math.max(1,(all.size()+pageSize-1)/pageSize);int current=Math.min(Math.max(0,page),totalPages-1);AdminGui holder=new AdminGui(this,player,all,current,confirmId);GuiBuilder builder=factory.builder(config,holder,holder.placeholders(totalPages),Map.of("close",e->player.closeInventory(),"prev",e->openAdmin(player,current-1,null),"next",e->openAdmin(player,current+1,null)));List<Integer> slots=builder.contentSlots(' ');for(int i=0;i<slots.size();i++){int index=current*pageSize+i;if(index>=all.size())break;Farmer farmer=all.get(index);builder.slot(slots.get(i),adminIcon(farmer,farmer.getId().equals(confirmId)),e->adminClick(player,farmer,current,confirmId,e));}open(player,holder,builder);}
    private void adminClick(Player player,Farmer farmer,int page,UUID confirmId,org.bukkit.event.inventory.InventoryClickEvent event){org.bukkit.event.inventory.ClickType click=event.getClick();if(click==org.bukkit.event.inventory.ClickType.LEFT){adminTeleport(player,farmer);return;}if(click==org.bukkit.event.inventory.ClickType.SHIFT_RIGHT){if(farmer.getId().equals(confirmId)){if(adminDelete(player,farmer))openAdmin(player,page,null);}else openAdmin(player,page,farmer.getId());}}
    private ItemStack adminIcon(Farmer farmer,boolean confirming){ItemStack head=new ItemStack(Material.PLAYER_HEAD);Map<String,Object> values=new HashMap<>();values.put("id",farmer.getId().toString().substring(0,8));values.put("owner",name(farmer.getOwnerId()));values.put("level",farmer.getLevel().level());values.put("stored",farmer.totalAmount());values.put("capacity",farmer.getLevel().capacity());values.put("world",farmer.getWorldName());values.put("region",farmer.getRegionId());values.put("earned",money(farmer.getTotalEarned()));List<net.kyori.adventure.text.Component> lore=new ArrayList<>(List.of(com.lbfarmer.util.MessageUtil.component("<gray>Owner: <white>{owner}</white></gray>",values),com.lbfarmer.util.MessageUtil.component("<gray>Level: <white>{level}</white></gray>",values),com.lbfarmer.util.MessageUtil.component("<gray>Stored: <white>{stored}/{capacity}</white></gray>",values),com.lbfarmer.util.MessageUtil.component("<gray>Region: <white>{world} @ {region}</white></gray>",values),com.lbfarmer.util.MessageUtil.component("<gray>Total earned: <white>{earned}</white></gray>",values)));lore.add(confirming?com.lbfarmer.util.MessageUtil.component("<red>Shift-right again to confirm deletion</red>"):com.lbfarmer.util.MessageUtil.component("<yellow>Left: teleport</yellow> <dark_gray>|</dark_gray> <yellow>Shift-right: delete</yellow>"));org.bukkit.inventory.meta.ItemMeta meta=head.getItemMeta();if(meta!=null){if(meta instanceof org.bukkit.inventory.meta.SkullMeta skull)skull.setOwningPlayer(Bukkit.getOfflinePlayer(farmer.getOwnerId()));meta.displayName(com.lbfarmer.util.MessageUtil.component("<aqua>#{id}</aqua> <white>{owner}</white>",values));meta.lore(lore);head.setItemMeta(meta);}return head;}
    public void adminTeleport(Player player,Farmer farmer){org.bukkit.World world=Bukkit.getWorld(farmer.getWorldId());if(world==null){player.sendMessage(com.lbfarmer.util.MessageUtil.prefixed("<red>World <white>{world}</white> is not loaded.</red>",Map.of("world",farmer.getWorldName())));return;}player.closeInventory();player.teleportAsync(new org.bukkit.Location(world,farmer.getX(),farmer.getY(),farmer.getZ()));player.sendMessage(com.lbfarmer.util.MessageUtil.prefixed("<green>Teleporting to farmer <white>#{id}</white>.</green>",Map.of("id",farmer.getId().toString().substring(0,8))));}
    public boolean adminDelete(Player player,Farmer farmer){Farmer removed=farmers.getFarmer(farmer.getId());if(removed==null){player.sendMessage(com.lbfarmer.util.MessageUtil.prefixed("<red>Farmer <white>#{id}</white> no longer exists.</red>",Map.of("id",farmer.getId().toString().substring(0,8))));return false;}farmers.remove(farmer.getId());visualRemove(removed);Bukkit.getPluginManager().callEvent(new FarmerDeleteEvent(removed,player));player.sendMessage(com.lbfarmer.util.MessageUtil.prefixed("<green>Deleted farmer <white>#{id}</white> owned by <white>{owner}</white>.</green>",Map.of("id",removed.getId().toString().substring(0,8),"owner",name(removed.getOwnerId()))));return true;}
    public void adminGive(org.bukkit.command.CommandSender admin,Player target){String region=access.regionAt(target);if(!hooks.region().map(h->h.isAvailable()&&h.canBuild(target.getUniqueId(),target.getLocation())).orElse(false)){admin.sendMessage(com.lbfarmer.util.MessageUtil.prefixed("<red>{player} cannot build at their current location.</red>",Map.of("player",target.getName())));return;}org.bukkit.World world=target.getWorld();if(!limits.canCreate(target.getUniqueId(),world.getName(),region)){admin.sendMessage(com.lbfarmer.util.MessageUtil.prefixed("<red>{player} has reached their farmer limit for this area.</red>",Map.of("player",target.getName())));return;}Farmer farmer=farmers.createFarmer(target.getUniqueId(),world.getUID(),world.getName(),region,target.getLocation().getX(),target.getLocation().getY(),target.getLocation().getZ(),configs.levels().getLevel(1));if(farmer==null){admin.sendMessage(com.lbfarmer.util.MessageUtil.prefixed("<red>Could not create a farmer for {player}.</red>",Map.of("player",target.getName())));return;}Bukkit.getPluginManager().callEvent(new FarmerCreateEvent(farmer));visualCreate(farmer);Map<String,Object> values=new HashMap<>();values.put("player",target.getName());values.put("admin",admin.getName());values.put("id",farmer.getId().toString().substring(0,8));admin.sendMessage(com.lbfarmer.util.MessageUtil.prefixed("<green>Created free farmer <white>#{id}</white> for <white>{player}</white>.</green>",values));notifications.chat(target,com.lbfarmer.util.MessageUtil.prefixed("<green>{admin} placed a farmer for you.</green>",values));}
    public void adminRemove(org.bukkit.command.CommandSender sender,String playerName,String idArg){org.bukkit.OfflinePlayer target=Bukkit.getOfflinePlayer(playerName);List<Farmer> owned=farmers.findByOwner(target.getUniqueId());if(owned.isEmpty()){sender.sendMessage(com.lbfarmer.util.MessageUtil.prefixed("<red>{player} has no farmers.</red>",Map.of("player",playerName)));return;}Farmer victim=null;if(idArg!=null){UUID id;try{id=UUID.fromString(idArg);}catch(IllegalArgumentException ex){id=null;}if(id==null){sender.sendMessage(com.lbfarmer.util.MessageUtil.prefixed("<red>Invalid farmer id <white>{id}</white>.</red>",Map.of("id",idArg)));return;}for(Farmer f:owned)if(f.getId().equals(id)){victim=f;break;}if(victim==null){sender.sendMessage(com.lbfarmer.util.MessageUtil.prefixed("<red>{player} has no farmer with id <white>{id}</white>.</red>",Map.of("player",playerName,"id",idArg)));return;}}else if(owned.size()==1)victim=owned.get(0);else{sender.sendMessage(com.lbfarmer.util.MessageUtil.prefixed("<yellow>{player} has {count} farmers; specify one:</yellow>",Map.of("player",playerName,"count",owned.size())));for(Farmer f:owned)sender.sendMessage(com.lbfarmer.util.MessageUtil.component("<gray>- <white>{id}</white> <dark_gray>({world} @ {region})</dark_gray></gray>",Map.of("id",f.getId().toString(),"world",f.getWorldName(),"region",f.getRegionId())));sender.sendMessage(com.lbfarmer.util.MessageUtil.component("<yellow>Usage: /lbf remove <player> [id]</yellow>",Map.of()));return;}Farmer removed=farmers.remove(victim.getId());if(removed==null){sender.sendMessage(com.lbfarmer.util.MessageUtil.prefixed("<red>Farmer could not be removed.</red>",Map.of()));return;}visualRemove(removed);Bukkit.getPluginManager().callEvent(new FarmerDeleteEvent(removed,sender instanceof Player p?p:null));sender.sendMessage(com.lbfarmer.util.MessageUtil.prefixed("<green>Removed farmer <white>#{id}</white> owned by <white>{player}</white>.</green>",Map.of("id",removed.getId().toString().substring(0,8),"player",playerName)));}

    /* ---------- Logs menu (uxmFarmer FarmerLogsGUI port) ---------- */
    public void openLogs(Player player,Farmer farmer,int page){
        Farmer current=access.current(farmer);
        if(current==null||!access.canOpen(player,current,FarmerRole.MEMBER)){feedback(player,configs.lang().get("gui.access-revoked"));return;}
        List<FarmerLog> logs=new ArrayList<>(current.getLogs());
        logs.sort(Comparator.comparing(FarmerLog::createdAt).reversed());
        GuiConfig config=configs.gui("logs-gui");
        int pageSize=0;for(String row:config.layout())for(char symbol:row.toCharArray())if(symbol==' ')pageSize++;
        if(pageSize==0)pageSize=21;
        int totalPages=Math.max(1,(logs.size()+pageSize-1)/pageSize);
        int safePage=Math.min(Math.max(0,page),totalPages-1);
        LogsGui holder=new LogsGui(this,player,current,safePage);
        GuiBuilder builder=factory.builder(config,holder,holder.placeholders(totalPages),
                Map.of("back",e->openMain(player,current),"close",e->player.closeInventory(),
                        "prev-page",e->openLogs(player,current,safePage-1),"next-page",e->openLogs(player,current,safePage+1)));
        List<Integer> slots=builder.contentSlots(' ');
        for(int i=0;i<slots.size();i++){
            int index=safePage*pageSize+i;
            if(index>=logs.size())break;
            builder.slot(slots.get(i),logIcon(logs.get(index)),e->{});
        }
        open(player,holder,builder);
    }
    public void runLogs(Player player,Farmer farmer,int page,int slot){
        String action=actionAt(configs.gui("logs-gui"),slot);
        switch(action){
            case "back"->openMain(player,farmer);
            case "prev-page"->openLogs(player,farmer,page-1);
            case "next-page"->openLogs(player,farmer,page+1);
            case "close"->player.closeInventory();
            default->{}
        }
    }
    private ItemStack logIcon(FarmerLog log){
        ItemStack item=new ItemStack(Material.PAPER);
        ItemMeta meta=item.getItemMeta();
        if(meta!=null){
            meta.displayName(com.lbfarmer.util.MessageUtil.component("<yellow>"+log.type().name()+"</yellow>"));
            meta.lore(List.of(com.lbfarmer.util.MessageUtil.component("<gray>"+log.detail()+"</gray>"),
                    com.lbfarmer.util.MessageUtil.component("<dark_gray>"+log.createdAt()+"</dark_gray>")));
            item.setItemMeta(meta);
        }
        return item;
    }

    /* ---------- Permissions menu (uxmFarmer PermissionListGUI port) ---------- */
    public void openPermissions(Player player,Farmer farmer){
        Farmer current=access.current(farmer);
        if(current==null||!access.owner(player,current)){feedback(player,configs.lang().get("gui.owner-only"));return;}
        PermissionsGui holder=new PermissionsGui(this,player,current);
        GuiBuilder builder=factory.builder(configs.gui("permissions-gui"),holder,holder.placeholders(),
                Map.of("back",e->openMain(player,current),"close",e->player.closeInventory()));
        List<Integer> slots=builder.contentSlots(' ');
        List<FarmerRank.FarmerPermission> perms=List.of(FarmerRank.FarmerPermission.values());
        for(int i=0;i<slots.size()&&i<perms.size();i++){
            FarmerRank.FarmerPermission perm=perms.get(i);
            builder.slot(slots.get(i),permissionIcon(current,perm),e->toggleRankPermission(player,current,perm));
        }
        open(player,holder,builder);
    }
    public void runPermissions(Player player,Farmer farmer,int slot){
        String action=actionAt(configs.gui("permissions-gui"),slot);
        if(action.equals("back"))openMain(player,farmer);
        else if(action.equals("close"))player.closeInventory();
        else openPermissions(player,farmer);
    }
    private void toggleRankPermission(Player player,Farmer farmer,FarmerRank.FarmerPermission perm){
        Farmer current=access.current(farmer);
        if(current==null||!access.owner(player,current)){feedback(player,configs.lang().get("gui.owner-only"));return;}
        Map<String,java.util.Set<String>> ranks=current.getRankPermissions();
        java.util.Set<String> member=ranks.getOrDefault("member",Set.of());
        boolean enabled=!member.contains(perm.name());
        current.setRankPermission("member",perm.name(),enabled);
        openPermissions(player,current);
    }
    private ItemStack permissionIcon(Farmer farmer,FarmerRank.FarmerPermission perm){
        boolean enabled=farmer.getRankPermissions().getOrDefault("member",Set.of()).contains(perm.name());
        ItemStack item=new ItemStack(enabled?Material.LIME_DYE:Material.GRAY_DYE);
        ItemMeta meta=item.getItemMeta();
        if(meta!=null){
            meta.displayName(com.lbfarmer.util.MessageUtil.component((enabled?"<green>":"<gray>")+perm.name()));
            meta.lore(List.of(com.lbfarmer.util.MessageUtil.component(enabled?"<green>Enabled</green>":"<gray>Click to enable</gray>")));
            item.setItemMeta(meta);
        }
        return item;
    }

    /* ---------- Appearance menu (uxmFarmer Appearance/Entity/Profession/Glow port) ---------- */
    public void openAppearance(Player player,Farmer farmer){
        Farmer current=access.current(farmer);
        if(current==null||!access.owner(player,current)){feedback(player,configs.lang().get("gui.owner-only"));return;}
        AppearanceGui holder=new AppearanceGui(this,player,current);
        GuiConfig config=configs.gui("appearance-gui");
        open(player,holder,factory.builder(config,holder,holder.placeholders(),Map.of(
                "appearance-entity",e->cycleEntity(player,current),
                "appearance-baby",e->{Farmer f=access.current(current);if(f!=null){f.setBaby(!f.isBaby());visualUpdate(f);}openAppearance(player,current);},
                "appearance-profession",e->cycleProfession(player,current),
                "appearance-glow",e->{Farmer f=access.current(current);if(f!=null){f.setGlowing(!f.isGlowing());visualUpdate(f);}openAppearance(player,current);},
                "appearance-glow-color",e->cycleGlowColor(player,current),
                "back",e->openManage(player,current,false),
                "close",e->player.closeInventory())));
    }
    public void runAppearance(Player player,Farmer farmer,int slot){
        String action=actionAt(configs.gui("appearance-gui"),slot);
        switch(action){
            case "appearance-entity"->cycleEntity(player,farmer);
            case "appearance-baby"->{Farmer f=access.current(farmer);if(f!=null){f.setBaby(!f.isBaby());visualUpdate(f);}openAppearance(player,farmer);}
            case "appearance-profession"->cycleProfession(player,farmer);
            case "appearance-glow"->{Farmer f=access.current(farmer);if(f!=null){f.setGlowing(!f.isGlowing());visualUpdate(f);}openAppearance(player,farmer);}
            case "appearance-glow-color"->cycleGlowColor(player,farmer);
            case "back"->openManage(player,farmer,false);
            case "close"->player.closeInventory();
            default->{}
        }
    }
    private static final List<String> ENTITIES=List.of("VILLAGER","IRON_GOLEM","ALLAY","COW","SHEEP","PIG","ZOMBIE","SKELETON");
    private static final List<String> PROFESSIONS=List.of("FARMER","LIBRARIAN","CLERIC","ARMORER","BUTCHER","CARTOGRAPHER","FISHERMAN","FLETCHER","LEATHERWORKER","MASON","SHEPHERD","TOOLSMITH","WEAPONSMITH","NITWIT","NONE");
    private static final List<String> GLOW_COLORS=List.of("WHITE","BLUE","RED","GREEN","YELLOW","AQUA","GOLD","LIGHT_PURPLE");
    private void cycleEntity(Player player,Farmer farmer){
        Farmer f=access.current(farmer);
        if(f==null)return;
        int i=(ENTITIES.indexOf(f.getEntityType())+1+ENTITIES.size())%ENTITIES.size();
        f.setEntityType(ENTITIES.get(i));
        visualUpdate(f);
        openAppearance(player,farmer);
    }
    private void cycleProfession(Player player,Farmer farmer){
        Farmer f=access.current(farmer);
        if(f==null)return;
        int i=(PROFESSIONS.indexOf(f.getProfession())+1+PROFESSIONS.size())%PROFESSIONS.size();
        f.setProfession(PROFESSIONS.get(i));
        visualUpdate(f);
        openAppearance(player,farmer);
    }
    private void cycleGlowColor(Player player,Farmer farmer){
        Farmer f=access.current(farmer);
        if(f==null)return;
        int i=(GLOW_COLORS.indexOf(f.getGlowColor())+1+GLOW_COLORS.size())%GLOW_COLORS.size();
        f.setGlowColor(GLOW_COLORS.get(i));
        visualUpdate(f);
        openAppearance(player,farmer);
    }

    /** Sells stored XP from the main menu. */
    public void doSellXp(Player player,Farmer farmer){
        if(!access.canOpen(player,farmer,FarmerRole.MEMBER)){feedback(player,configs.lang().get("gui.access-revoked"));return;}
        var sale=com.lbfarmer.LbFarmerPlugin.getInstance().sellService().sellXp(player,farmer);
        feedback(player,sale.isPresent()?"<green>Sold XP for <white>"+String.format(Locale.ROOT,"%.2f",sale.get().net())+"</white>.</green>":"<yellow>There is no XP to sell.</yellow>");
        openMain(player,access.current(farmer));
    }

    /* ---------- Product levels menu ---------- */
    public void openProduct(Player player,Farmer farmer,int page){
        Farmer current=access.current(farmer);
        if(current==null||!access.owner(player,current)){feedback(player,configs.lang().get("gui.owner-only"));return;}
        List<String> keys=new ArrayList<>(com.lbfarmer.LbFarmerPlugin.getInstance().configs().products().all().keySet());
        keys.sort(String.CASE_INSENSITIVE_ORDER);
        GuiConfig config=configs.gui("product-gui");
        int pageSize=0;for(String row:config.layout())for(char symbol:row.toCharArray())if(symbol==' ')pageSize++;
        if(pageSize==0)pageSize=21;
        int totalPages=Math.max(1,(keys.size()+pageSize-1)/pageSize);
        int safePage=Math.min(Math.max(0,page),totalPages-1);
        ProductGui holder=new ProductGui(this,player,current,safePage);
        GuiBuilder builder=factory.builder(config,holder,holder.placeholders(totalPages),
                Map.of("back",e->openManage(player,current,false),"close",e->player.closeInventory(),
                        "prev-page",e->openProduct(player,current,safePage-1),"next-page",e->openProduct(player,current,safePage+1)));
        List<Integer> slots=builder.contentSlots(' ');
        for(int i=0;i<slots.size();i++){
            int index=safePage*pageSize+i;
            if(index>=keys.size())break;
            String key=keys.get(index);
            builder.slot(slots.get(i),productIcon(current,key),e->upgradeProduct(player,current,key,safePage));
        }
        open(player,holder,builder);
    }
    public void runProduct(Player player,Farmer farmer,int page,int slot){
        String action=actionAt(configs.gui("product-gui"),slot);
        switch(action){
            case "back"->openManage(player,farmer,false);
            case "prev-page"->openProduct(player,farmer,page-1);
            case "next-page"->openProduct(player,farmer,page+1);
            case "close"->player.closeInventory();
            default->{}
        }
    }
    private void upgradeProduct(Player player,Farmer farmer,String key,int page){
        Farmer current=access.current(farmer);
        if(current==null||!access.owner(player,current)){feedback(player,configs.lang().get("gui.owner-only"));return;}
        var service=com.lbfarmer.LbFarmerPlugin.getInstance().productService();
        if(service==null){feedback(player,"<red>Product upgrades are unavailable.</red>");return;}
        var result=service.upgrade(player,current,key);
        feedback(player,configs.lang().get(result.messageKey()),result.values());
        Farmer fresh=access.current(farmer);
        if(fresh!=null)markers.update(fresh);
        openProduct(player,farmer,page);
    }
    private ItemStack productIcon(Farmer farmer,String key){
        var products=com.lbfarmer.LbFarmerPlugin.getInstance().configs().products();
        var items=com.lbfarmer.LbFarmerPlugin.getInstance().configs().items();
        int level=farmer.productLevel(key);
        double unit=products.unitPrice(key,level,items.price(key));
        long capacity=products.capacity(key,level,farmer.getLevel().capacity());
        long stock=farmer.amount(key);
        Material material=Material.matchMaterial(key);
        if(material==null||!material.isItem())material=Material.PAPER;
        ItemStack item=new ItemStack(material);
        ItemMeta meta=item.getItemMeta();
        if(meta!=null){
            meta.displayName(com.lbfarmer.util.MessageUtil.component("<yellow>"+key+"</yellow> <gray>Lv."+level+"</gray>"));
            meta.lore(List.of(
                    com.lbfarmer.util.MessageUtil.component("<gray>Stock: <white>"+stock+"/"+capacity+"</white></gray>"),
                    com.lbfarmer.util.MessageUtil.component("<gray>Unit price: <white>"+String.format(Locale.ROOT,"%.2f",unit)+"</white></gray>"),
                    com.lbfarmer.util.MessageUtil.component("<yellow>Click to upgrade</yellow>")));
            item.setItemMeta(meta);
        }
        return item;
    }

    /* ---------- Conversions menu ---------- */
    public void openConversions(Player player,Farmer farmer){
        Farmer current=access.current(farmer);
        if(current==null||!access.canOpen(player,current,FarmerRole.MEMBER)){feedback(player,configs.lang().get("gui.access-revoked"));return;}
        ConversionsGui holder=new ConversionsGui(this,player,current);
        GuiConfig config=configs.gui("conversions-gui");
        GuiBuilder builder=factory.builder(config,holder,holder.placeholders(),
                Map.of("back",e->openManage(player,current,false),"close",e->player.closeInventory()));
        int size=config.rows()*9;
        for(var entry:com.lbfarmer.LbFarmerPlugin.getInstance().configs().conversions().all().entrySet()){
            var conversion=entry.getValue();
            int slot=conversion.slot();
            if(slot<0||slot>=size)continue;
            builder.slot(slot,conversionIcon(conversion),
                    e->runConversion(player,current,conversion.id(),e.getClick().isShiftClick()));
        }
        open(player,holder,builder);
    }
    public void runConversions(Player player,Farmer farmer,int slot,boolean bulk){
        String action=actionAt(configs.gui("conversions-gui"),slot);
        if(action.equals("back"))openManage(player,farmer,false);
        else if(action.equals("close"))player.closeInventory();
    }
    private void runConversion(Player player,Farmer farmer,String id,boolean bulk){
        Farmer current=access.current(farmer);
        if(current==null||!access.canOpen(player,current,FarmerRole.MEMBER)){feedback(player,configs.lang().get("gui.access-revoked"));return;}
        var service=com.lbfarmer.LbFarmerPlugin.getInstance().conversionService();
        if(service==null){feedback(player,"<red>Conversions are unavailable.</red>");return;}
        var result=service.convert(player,current,id,bulk);
        feedback(player,configs.lang().get(result.messageKey()),result.values());
        openConversions(player,farmer);
    }
    private ItemStack conversionIcon(com.lbfarmer.config.ConversionConfig.Conversion conversion){
        Material material=Material.matchMaterial(conversion.material());
        if(material==null||!material.isItem())material=Material.PAPER;
        ItemStack item=new ItemStack(material);
        ItemMeta meta=item.getItemMeta();
        if(meta!=null){
            meta.displayName(com.lbfarmer.util.MessageUtil.component(conversion.name()));
            List<net.kyori.adventure.text.Component> lore=new ArrayList<>();
            for(String line:conversion.lore())lore.add(com.lbfarmer.util.MessageUtil.component(line));
            meta.lore(lore);
            if(conversion.modelData()>0)meta.setCustomModelData(conversion.modelData());
            item.setItemMeta(meta);
        }
        return item;
    }
}