package com.lbfarmer.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

/** Safe Adventure/MiniMessage and legacy message formatting. */
public final class MessageUtil {
    private static final MiniMessage MINI=MiniMessage.miniMessage(); private static final LegacyComponentSerializer LEGACY=LegacyComponentSerializer.builder().character('&').hexColors().useUnusualXRepeatedCharacterHexFormat().build(); private static final Pattern TAG=Pattern.compile("<[/!?]?[a-zA-Z][^>]*>");
    /** Default branded prefix. */ public static final Component PREFIX=MINI.deserialize("<gradient:#b75cff:#7040ff><bold>[lbFarmer]</bold></gradient> ");
    private MessageUtil(){}
    public static Component component(String message){return component(message,Map.of());}
    public static Component component(String message,Map<String,?> placeholders){String rendered=Objects.requireNonNullElse(message,"");for(var entry:placeholders.entrySet())rendered=rendered.replace("{"+entry.getKey()+"}",escape(String.valueOf(entry.getValue())));rendered=applyPlaceholders(null,rendered);return TAG.matcher(rendered).find()?MINI.deserialize(rendered):LEGACY.deserialize(rendered);}
    public static Component component(org.bukkit.entity.Player player,String message,Map<String,?> placeholders){String rendered=Objects.requireNonNullElse(message,"");for(var entry:placeholders.entrySet())rendered=rendered.replace("{"+entry.getKey()+"}",escape(String.valueOf(entry.getValue())));rendered=applyPlaceholders(player,rendered);return TAG.matcher(rendered).find()?MINI.deserialize(rendered):LEGACY.deserialize(rendered);}
    public static Component prefixed(String message,Map<String,?> values){return PREFIX.append(component(message,values));}
    /** Legacy compatibility output. */ public static String color(String message){return LegacyComponentSerializer.legacySection().serialize(component(message));}
    private static String escape(String value){return value.replace("\\","\\\\").replace("<","\\<");}

    /**
     * Applies PlaceholderAPI placeholders via reflection when the plugin is
     * present (uxmFarmer parity for %...% and PAPI-gated upgrade requirements).
     * Fail-closed: returns the input unchanged when unavailable.
     */
    public static String applyPlaceholders(org.bukkit.entity.Player player,String text){
        if(text==null||!text.contains("%"))return text;
        try{
            if(org.bukkit.Bukkit.getPluginManager().getPlugin("PlaceholderAPI")==null)return text;
            Class<?> clazz=Class.forName("me.clip.placeholderapi.PlaceholderAPI",false,MessageUtil.class.getClassLoader());
            java.lang.reflect.Method method=player==null
                    ?clazz.getMethod("setPlaceholders",org.bukkit.OfflinePlayer.class,String.class)
                    :clazz.getMethod("setPlaceholders",org.bukkit.entity.Player.class,String.class);
            Object out=method.invoke(null,player==null?null:player,text);
            return out instanceof String s?s:text;
        }catch(Exception|LinkageError e){return text;}
    }
}
