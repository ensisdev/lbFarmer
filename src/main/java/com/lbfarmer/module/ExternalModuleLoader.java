package com.lbfarmer.module;

import com.lbfarmer.api.module.LbFarmerModule;

import java.io.File;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.List;
import java.util.ServiceLoader;
import java.util.logging.Logger;

/**
 * Loads third-party module jars from {@code plugins/lbFarmer/modules/*.jar}
 * via {@link ServiceLoader}. Fail-closed per jar: one broken module never
 * prevents the others (or the plugin) from loading.
 */
public final class ExternalModuleLoader implements AutoCloseable {
    private final File modulesDir;
    private final Logger logger;
    private final List<URLClassLoader> loaders = new ArrayList<>();
    private final List<LbFarmerModule> loaded = new ArrayList<>();

    public ExternalModuleLoader(File modulesDir, Logger logger) {
        this.modulesDir = modulesDir;
        this.logger = logger;
    }

    /** Scans the directory and returns successfully loaded modules. */
    public List<LbFarmerModule> loadAll() {
        loaded.clear();
        if (modulesDir == null) return List.copyOf(loaded);
        if (!modulesDir.isDirectory() && !modulesDir.mkdirs()) return List.copyOf(loaded);
        File[] jars = modulesDir.listFiles((dir, name) -> name.toLowerCase(java.util.Locale.ROOT).endsWith(".jar"));
        if (jars == null) return List.copyOf(loaded);
        for (File jar : jars) loadJar(jar);
        return List.copyOf(loaded);
    }

    private void loadJar(File jar) {
        try {
            URLClassLoader loader = new URLClassLoader(new URL[]{jar.toURI().toURL()},
                    getClass().getClassLoader());
            loaders.add(loader);
            int count = 0;
            for (LbFarmerModule module : ServiceLoader.load(LbFarmerModule.class, loader)) {
                try {
                    module.onLoad();
                    loaded.add(module);
                    count++;
                    logger.info("Loaded external module " + module.getId() + " from " + jar.getName());
                } catch (Exception | LinkageError e) {
                    logger.warning("External module failed onLoad in " + jar.getName() + ": " + e);
                }
            }
            if (count == 0)
                logger.warning("No LbFarmerModule services found in " + jar.getName()
                        + " (needs META-INF/services/com.lbfarmer.api.module.LbFarmerModule).");
        } catch (Exception | LinkageError e) {
            logger.warning("Could not load module jar " + jar.getName() + ": " + e);
        }
    }

    public List<LbFarmerModule> loaded() { return List.copyOf(loaded); }

    @Override public void close() {
        for (LbFarmerModule module : loaded) {
            try {
                module.onUnload();
            } catch (Exception | LinkageError ignored) { }
        }
        loaded.clear();
        for (URLClassLoader loader : loaders) {
            try {
                loader.close();
            } catch (Exception ignored) { }
        }
        loaders.clear();
    }
}
