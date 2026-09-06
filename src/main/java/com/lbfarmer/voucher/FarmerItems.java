package com.lbfarmer.voucher;

import com.lbfarmer.LbFarmerPlugin;
import com.lbfarmer.config.LangConfig;
import com.lbfarmer.util.ItemBuilder;
import com.lbfarmer.util.MessageUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import java.util.ArrayList;
import java.util.List;

/** Factory and reader for redeemable farmer vouchers and throwable farmer eggs. */
public final class FarmerItems {
    public static final NamespacedKey VOUCHER_KEY=new NamespacedKey("lbfarmer","voucher");
    public static final NamespacedKey EGG_KEY=new NamespacedKey("lbfarmer","farmer-egg");

    private FarmerItems(){}

    /** Builds a farmer voucher item for the given level (clamped to the configured level range). */
    public static ItemStack voucher(Plugin plugin,int level){
        Material material=plugin instanceof LbFarmerPlugin p?p.configs().main().voucherMaterial():Material.PAPER;
        return tagged(plugin,new ItemBuilder(material),level,"voucher",VOUCHER_KEY);
    }

    /** Builds a throwable farmer egg item for the given level (clamped to the configured level range). */
    public static ItemStack egg(Plugin plugin,int level){
        return tagged(plugin,new ItemBuilder(Material.EGG),level,"egg",EGG_KEY);
    }

    /** Returns the farmer level stored on a voucher item, or null when untagged. */
    public static Integer voucherLevel(ItemStack item){return level(item,VOUCHER_KEY);}

    /** Returns the farmer level stored on a farmer egg item, or null when untagged. */
    public static Integer eggLevel(ItemStack item){return level(item,EGG_KEY);}

    /** Clamps a requested level into 1..maxLevel using the plugin's level catalogue when available. */
    public static int clampLevel(Plugin plugin,int level){
        int max=Integer.MAX_VALUE;
        if(plugin instanceof LbFarmerPlugin p)max=p.configs().levels().all().keySet().stream().mapToInt(Integer::intValue).max().orElse(1);
        return clamp(level,max);
    }

    /** Clamps a requested level into 1..maxLevel. */
    public static int clamp(int level,int maxLevel){return Math.max(1,Math.min(maxLevel,level));}

    private static ItemStack tagged(Plugin plugin,ItemBuilder builder,int level,String prefix,NamespacedKey key){
        int clamped=clampLevel(plugin,level);
        LangConfig lang=plugin instanceof LbFarmerPlugin p?p.configs().lang():null;
        String levelText=String.valueOf(clamped);
        String rawName=lang==null?defaultName(prefix):lang.get(prefix+".name");
        Component name=MessageUtil.component(rawName.replace("{level}",levelText));
        List<String> lines=lang==null?defaultLore(prefix):lang.getList(prefix+".lore");
        List<Component> lore=new ArrayList<>();
        for(String line:lines)lore.add(MessageUtil.component(line.replace("{level}",levelText)));
        ItemStack item=builder.name(name).lore(lore).build();
        ItemMeta meta=item.getItemMeta();
        if(meta!=null){
            meta.getPersistentDataContainer().set(key,PersistentDataType.INTEGER,clamped);
            item.setItemMeta(meta);
        }
        return item;
    }

    private static Integer level(ItemStack item,NamespacedKey key){
        if(item==null)return null;
        ItemMeta meta=item.getItemMeta();
        if(meta==null)return null;
        return meta.getPersistentDataContainer().get(key,PersistentDataType.INTEGER);
    }

    private static String defaultName(String prefix){
        return prefix.equals("voucher")?"<gradient:#b8860b:#ffd700>Farmer Voucher</gradient>":"<gradient:#3cb371:#98fb98>Farmer Egg</gradient>";
    }

    private static List<String> defaultLore(String prefix){
        return prefix.equals("voucher")
                ?List.of("<gray>Right-click to place a farmer where you stand.</gray>","<dark_gray>·</dark_gray> <gray>Level <white>{level}</white></gray>")
                :List.of("<gray>Throw to hatch a farmer where it lands.</gray>","<dark_gray>·</dark_gray> <gray>Level <white>{level}</white></gray>");
    }
}
