package com.lbfarmer.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.plugin.PluginMock;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies that stale user lang files receive missing keys from the bundled
 * resources on load, keep their customized values, and that LangConfig falls
 * back to bundled defaults at runtime.
 */
class LangAutoUpdateTest {

    private ServerMock server;
    private PluginMock plugin;
    private File dataFolder;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.createMockPlugin();
        dataFolder = plugin.getDataFolder();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private YamlConfiguration loadBundled(String path) throws Exception {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream(path)) {
            assertNotNull(in, "bundled resource should exist: " + path);
            return YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
    }

    private void writeStaleLang(String name, String content) throws Exception {
        File langDir = new File(dataFolder, "lang");
        assertTrue(langDir.mkdirs() || langDir.isDirectory());
        Files.writeString(new File(langDir, name).toPath(), content, StandardCharsets.UTF_8);
    }

    private void assertMergedWithBundled(String langFileName, YamlConfiguration onDisk, String... preservedKeys) throws Exception {
        YamlConfiguration bundled = loadBundled("lang/" + langFileName);
        List<String> preserved = List.of(preservedKeys);
        for (String key : bundled.getKeys(true)) {
            if (bundled.isConfigurationSection(key) || preserved.contains(key)) {
                continue;
            }
            assertEquals(bundled.get(key), onDisk.get(key), "bundled key should be merged into " + langFileName + ": " + key);
        }
    }

    @Test
    void staleEnglishLangReceivesMissingKeysAndKeepsUserValues() throws Exception {
        writeStaleLang("en.yml", "general:\n  no-permission: '<red>CUSTOM PERMISSION MESSAGE</red>'\n");

        ConfigManager config = new ConfigManager(plugin);
        config.load();

        File langFile = new File(dataFolder, "lang/en.yml");
        YamlConfiguration onDisk = YamlConfiguration.loadConfiguration(langFile);

        // Existing user customization is preserved.
        assertEquals("<red>CUSTOM PERMISSION MESSAGE</red>", onDisk.getString("general.no-permission"));
        // All bundled keys are present on disk with bundled values.
        assertMergedWithBundled("en.yml", onDisk, "general.no-permission");

        // The freshly loaded state exposes merged and customized values.
        YamlConfiguration bundled = loadBundled("lang/en.yml");
        assertEquals(bundled.getString("voucher.name"), config.lang().get("voucher.name"));
        assertEquals(bundled.getString("egg.name"), config.lang().get("egg.name"));
        assertEquals("<red>CUSTOM PERMISSION MESSAGE</red>", config.lang().get("general.no-permission"));
    }

    @Test
    void staleTurkishLangIsMergedToo() throws Exception {
        writeStaleLang("tr.yml", "general:\n  reloaded: '<green>OZEL YENIDEN YUKLEME MESAJI</green>'\n");

        ConfigManager config = new ConfigManager(plugin);
        config.load();

        YamlConfiguration onDisk = YamlConfiguration.loadConfiguration(new File(dataFolder, "lang/tr.yml"));
        assertEquals("<green>OZEL YENIDEN YUKLEME MESAJI</green>", onDisk.getString("general.reloaded"));
        assertMergedWithBundled("tr.yml", onDisk, "general.reloaded");
    }

    @Test
    void freshLangFileIsNotRewrittenOnReload() throws Exception {
        ConfigManager config = new ConfigManager(plugin);
        config.load();

        File langFile = new File(dataFolder, "lang/en.yml");
        long before = langFile.lastModified();
        Thread.sleep(50);

        config.reload();

        assertEquals(before, langFile.lastModified(), "lang file without missing keys must not be rewritten");
    }

    @Test
    void langConfigFallsBackToBundledDefaults() {
        YamlConfiguration user = new YamlConfiguration();
        user.set("general.no-permission", "user-value");
        user.set("voucher.lore", List.of("user-line"));

        YamlConfiguration defaults = new YamlConfiguration();
        defaults.set("voucher.name", "bundled-value");
        defaults.set("voucher.lore", List.of("bundled-line-1", "bundled-line-2"));

        LangConfig lang = new LangConfig(user, defaults);
        assertEquals("user-value", lang.get("general.no-permission"));
        assertEquals("bundled-value", lang.get("voucher.name"));
        assertEquals(List.of("user-line"), lang.getList("voucher.lore"));
        assertEquals(List.of(), lang.getList("missing.list"));
        assertEquals("<red>Missing message: missing.key</red>", lang.get("missing.key"));
    }

    @Test
    void langConfigWithoutDefaultsKeepsLegacyBehavior() {
        YamlConfiguration user = new YamlConfiguration();
        user.set("general.no-permission", "user-value");

        LangConfig lang = new LangConfig(user);
        assertEquals("user-value", lang.get("general.no-permission"));
        assertEquals("<red>Missing message: voucher.name</red>", lang.get("voucher.name"));
        assertEquals(List.of(), lang.getList("voucher.lore"));
    }
}
