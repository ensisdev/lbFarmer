package com.lbfarmer.config;

import org.bukkit.configuration.file.FileConfiguration;
import java.util.List;
import java.util.Objects;

/** Typed localized-message source. */
public final class LangConfig {
    private final FileConfiguration config;
    private final FileConfiguration defaults;
    public LangConfig(FileConfiguration config){this(config,null);}
    public LangConfig(FileConfiguration config,FileConfiguration defaults){this.config=Objects.requireNonNull(config);this.defaults=defaults;}
    /** Returns the user value, else the bundled default, else a visible missing-key fallback. */
    public String get(String key){String value=config.getString(key);if(value==null&&defaults!=null)value=defaults.getString(key);return value==null?"<red>Missing message: "+key+"</red>":value;}
    /** Returns the user list when non-empty, else the bundled list, else an empty list. */
    public List<String> getList(String key){List<String> value=config.getStringList(key);if(value.isEmpty()&&defaults!=null)value=defaults.getStringList(key);return List.copyOf(value);}
}
