package com.lbfarmer.storage;

import com.lbfarmer.config.LevelsConfig;
import com.lbfarmer.farmer.Farmer;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** One-file-per-farmer YAML persistence via {@link FarmerCodec}. */
public final class YamlDataStore implements DataStore {
    private final JavaPlugin plugin; private final FarmerCodec codec; private File directory;
    public YamlDataStore(JavaPlugin plugin,LevelsConfig levels){this.plugin=Objects.requireNonNull(plugin);this.codec=new FarmerCodec(levels);}
    public void init(){directory=new File(plugin.getDataFolder(),"data/farmers");if(!directory.exists()&&!directory.mkdirs())throw new IllegalStateException("Cannot create "+directory);}
    public Farmer load(UUID id){File file=file(id);if(!file.isFile())return null;try{return codec.deserialize(org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(file).saveToString());}catch(Exception e){throw new IllegalStateException("Failed loading "+file.getName(),e);}}
    public Collection<Farmer> loadAll(){File[] files=directory.listFiles((d,n)->n.endsWith(".yml"));if(files==null)return List.of();List<Farmer> result=new ArrayList<>();for(File f:files)try{result.add(load(UUID.fromString(f.getName().substring(0,f.getName().length()-4))));}catch(Exception e){plugin.getLogger().severe(e.getMessage());}return List.copyOf(result);}
    public void save(Farmer f){try{java.nio.file.Files.write(file(f.getId()).toPath(),codec.serialize(f).getBytes(java.nio.charset.StandardCharsets.UTF_8));}catch(IOException e){throw new IllegalStateException("Failed saving farmer "+f.getId(),e);}}
    public void delete(UUID id){File f=file(id);if(f.exists()&&!f.delete())throw new IllegalStateException("Cannot delete "+f);}
    public void close(){}
    private File file(UUID id){if(directory==null)throw new IllegalStateException("store not initialized");return new File(directory,id+".yml");}
}