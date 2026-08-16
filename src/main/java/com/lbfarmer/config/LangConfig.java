package com.lbfarmer.config;

import org.bukkit.configuration.file.FileConfiguration;
import java.util.List;
import java.util.Objects;

/** Typed localized-message source. */
public final class LangConfig {
    private final FileConfiguration config;
    public LangConfig(FileConfiguration config){this.config=Objects.requireNonNull(config);}
    /** Returns a message or a visible missing-key fallback. */
    public String get(String key){String value=config.getString(key);return value==null?"<red>Missing message: "+key+"</red>":value;}
    public List<String> getList(String key){return List.copyOf(config.getStringList(key));}
}
