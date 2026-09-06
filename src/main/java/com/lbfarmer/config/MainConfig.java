package com.lbfarmer.config;

import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** Validated immutable view of general settings. */
public final class MainConfig {
    private final String language, hookProvider, storageType, mysqlHost, mysqlDatabase, mysqlUser, mysqlPassword, taxAccount;
    private final String moneyHook, priceSource, interactionHook;
    private final long autosaveSeconds, commandCooldownSeconds; private final double purchasePrice;
    private final int playerLimit, regionLimit, collectRadius, mysqlPort; private final long tickIntervalTicks;
    private final Set<String> enabledWorlds, disabledWorlds;
    private final boolean debug, hookAutoDetect, chat, actionbar, title, sound, particle, bossbar, taxEnabled, sellMultiplierEnabled, bstatsEnabled;
    private final int bstatsServiceId;
    private final boolean voucherEnabled, eggEnabled; private final Material voucherMaterial;
    private final double returnPercent;
    private final boolean disableGrowingIfFull, removeRemainingDrops, removeDropsIfFull, dropIfNotEnabled;
    private final double xpUnitPrice, xpTax; private final boolean xpSellableByDefault;
    private final boolean logCleanerEnabled; private final int logCleanAfter, logsToClean;

    public MainConfig(FileConfiguration c){
        language=nonBlank(c.getString("language"),"en");
        autosaveSeconds=positive(c.getLong("autosave-interval-seconds",300),300);
        playerLimit=Math.max(1,c.getInt("limits.player",3));
        regionLimit=Math.max(1,c.getInt("limits.region",1));
        enabledWorlds=set(c.getStringList("worlds.enabled"));
        disabledWorlds=set(c.getStringList("worlds.disabled"));
        hookAutoDetect=c.getBoolean("hooks.auto-detect",true);
        hookProvider=nonBlank(c.getString("hooks.provider"),"auto");
        moneyHook=nonBlank(c.getString("hooks.money"),"auto").toLowerCase(Locale.ROOT);
        priceSource=nonBlank(c.getString("hooks.price-source"),"default").toLowerCase(Locale.ROOT);
        interactionHook=nonBlank(c.getString("hooks.interaction"),"auto").toLowerCase(Locale.ROOT);
        commandCooldownSeconds=Math.max(0,c.getLong("command-cooldown-seconds",2));
        debug=c.getBoolean("debug",false);
        chat=c.getBoolean("notifications.chat",true);
        actionbar=c.getBoolean("notifications.actionbar",true);
        title=c.getBoolean("notifications.title",true);
        sound=c.getBoolean("notifications.sound",true);
        particle=c.getBoolean("notifications.particle",true);
        bossbar=c.getBoolean("notifications.bossbar",false);
        purchasePrice=Math.max(0,c.getDouble("farmer.purchase-price",1000));
        collectRadius=Math.max(0,c.getInt("farmer.collect-radius",5));
        tickIntervalTicks=Math.max(1,c.getLong("farmer.tick-interval-ticks",20));
        storageType=nonBlank(c.getString("data.storage-type"),"yaml").toLowerCase(Locale.ROOT);
        mysqlHost=nonBlank(c.getString("data.mysql.host"),"localhost");
        mysqlPort=Math.max(1,c.getInt("data.mysql.port",3306));
        mysqlDatabase=nonBlank(c.getString("data.mysql.database"),"lbfarmer");
        mysqlUser=nonBlank(c.getString("data.mysql.username"),"root");
        mysqlPassword=c.getString("data.mysql.password","");
        taxEnabled=c.getBoolean("economy.tax-enabled",false);
        taxAccount=c.getString("economy.tax-account","");
        sellMultiplierEnabled=c.getBoolean("economy.sell-multiplier-enabled",false);
        bstatsEnabled=c.getBoolean("metrics.bstats",true);
        bstatsServiceId=Math.max(0,c.getInt("metrics.bstats-service-id",0));
        voucherEnabled=c.getBoolean("voucher.enabled",true);
        Material parsed=Material.matchMaterial(c.getString("voucher.material","PAPER"));
        voucherMaterial=parsed==null?Material.PAPER:parsed;
        eggEnabled=c.getBoolean("egg.enabled",true);
        returnPercent=Math.min(100,Math.max(0,c.getDouble("farmer.return-percent",75)));
        disableGrowingIfFull=c.getBoolean("farm-manager.disable-growing-if-stock-is-full",true);
        removeRemainingDrops=c.getBoolean("farm-manager.remove-remaining-drops-from-ground",true);
        removeDropsIfFull=c.getBoolean("farm-manager.remove-drops-if-stock-is-full",true);
        dropIfNotEnabled=c.getBoolean("farm-manager.drop-items-to-ground-if-not-enabled-or-full",false);
        xpUnitPrice=Math.max(0,c.getDouble("xp-collector.unit-price",0.001));
        xpTax=Math.max(0,c.getDouble("xp-collector.tax",0.1));
        xpSellableByDefault=c.getBoolean("xp-collector.sellable-by-default",true);
        logCleanerEnabled=c.getBoolean("log-cleaner.enabled",true);
        logCleanAfter=Math.max(1,c.getInt("log-cleaner.clean-old-logs-after",50));
        logsToClean=Math.max(1,c.getInt("log-cleaner.logs-to-clean",25));
    }

    private static String nonBlank(String v,String d){return v==null||v.isBlank()?d:v.trim();}
    private static long positive(long v,long d){return v>0?v:d;}
    private static Set<String> set(java.util.List<String> list){Set<String>s=new HashSet<>();list.forEach(v->s.add(v.toLowerCase(Locale.ROOT)));return Set.copyOf(s);}

    public String language(){return language;} public long autosaveIntervalSeconds(){return autosaveSeconds;} public int playerLimit(){return playerLimit;}
    public int regionLimit(){return regionLimit;} public boolean hookAutoDetect(){return hookAutoDetect;} public String hookProvider(){return hookProvider;}
    public String moneyHook(){return Set.of("auto","vault","playerpoints").contains(moneyHook)?moneyHook:"auto";}
    public String priceSource(){return priceSource;}
    public String interactionHook(){return interactionHook;}
    public String regionProvider(){String p=hookProvider.toLowerCase(Locale.ROOT);return Set.of("auto","worldguard","towny","griefprevention","lands","protectionstones","griefdefender","ultimateclaims").contains(p)?p:"auto";}
    public long commandCooldownSeconds(){return commandCooldownSeconds;} public double purchasePrice(){return purchasePrice;}
    public boolean isDebug(){return debug;} public int collectRadius(){return collectRadius;} public long tickIntervalTicks(){return tickIntervalTicks;}
    public String storageType(){return storageType;} public String mysqlHost(){return mysqlHost;} public int mysqlPort(){return mysqlPort;}
    public String mysqlDatabase(){return mysqlDatabase;} public String mysqlUser(){return mysqlUser;} public String mysqlPassword(){return mysqlPassword;}
    public boolean taxEnabled(){return taxEnabled;} public String taxAccount(){return taxAccount;}
    public boolean sellMultiplierEnabled(){return sellMultiplierEnabled;}
    public boolean bstatsEnabled(){return bstatsEnabled;} public int bstatsServiceId(){return bstatsServiceId;}
    public boolean voucherEnabled(){return voucherEnabled;} public Material voucherMaterial(){return voucherMaterial;} public boolean eggEnabled(){return eggEnabled;}
    public double returnPercent(){return returnPercent;}
    public boolean disableGrowingIfFull(){return disableGrowingIfFull;}
    public boolean removeRemainingDrops(){return removeRemainingDrops;}
    public boolean removeDropsIfFull(){return removeDropsIfFull;}
    public boolean dropIfNotEnabled(){return dropIfNotEnabled;}
    public double xpUnitPrice(){return xpUnitPrice;} public double xpTax(){return xpTax;}
    public boolean xpSellableByDefault(){return xpSellableByDefault;}
    public boolean logCleanerEnabled(){return logCleanerEnabled;}
    public int logCleanAfter(){return logCleanAfter;} public int logsToClean(){return logsToClean;}
    public boolean isWorldEnabled(String world){String w=world.toLowerCase(Locale.ROOT);return !disabledWorlds.contains(w)&&(enabledWorlds.isEmpty()||enabledWorlds.contains(w));}
    public boolean chatNotifications(){return chat;} public boolean actionbarNotifications(){return actionbar;} public boolean titleNotifications(){return title;}
    public boolean soundNotifications(){return sound;} public boolean particleNotifications(){return particle;} public boolean bossbarNotifications(){return bossbar;}
}