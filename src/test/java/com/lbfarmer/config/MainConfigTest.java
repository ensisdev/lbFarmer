package com.lbfarmer.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.StringReader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MainConfigTest {

    private MainConfig load(String yaml) {
        return new MainConfig(YamlConfiguration.loadConfiguration(new StringReader(yaml)));
    }

    @Test
    void emptyConfigUsesDefaults() {
        MainConfig config = load("");
        assertEquals("en", config.language());
        assertEquals(300, config.autosaveIntervalSeconds());
        assertEquals(3, config.playerLimit());
        assertEquals(1, config.regionLimit());
        assertTrue(config.hookAutoDetect());
        assertEquals("auto", config.hookProvider());
        assertEquals("auto", config.regionProvider());
        assertEquals(2, config.commandCooldownSeconds());
        assertEquals(1000.0, config.purchasePrice());
        assertFalse(config.isDebug());
        assertEquals(5, config.collectRadius());
        assertEquals(20, config.tickIntervalTicks());
        assertEquals("yaml", config.storageType());
        assertFalse(config.taxEnabled());
        assertEquals("", config.taxAccount());
        assertTrue(config.bstatsEnabled());
        assertEquals(0, config.bstatsServiceId());
        assertTrue(config.isWorldEnabled("any_world"));
        assertTrue(config.chatNotifications());
        assertTrue(config.actionbarNotifications());
        assertTrue(config.titleNotifications());
        assertTrue(config.soundNotifications());
        assertTrue(config.particleNotifications());
        assertFalse(config.bossbarNotifications());
    }

    @Test
    void parsesExplicitValues() {
        MainConfig config = load("""
                language: tr
                autosave-interval-seconds: 60
                limits:
                  player: 10
                  region: 4
                hooks:
                  auto-detect: false
                  provider: worldguard
                command-cooldown-seconds: 7
                farmer:
                  purchase-price: 2500.0
                  collect-radius: 8
                  tick-interval-ticks: 40
                debug: true
                data:
                  storage-type: SQLITE
                economy:
                  tax-enabled: true
                  tax-account: Bank
                metrics:
                  bstats: false
                  bstats-service-id: 12345
                notifications:
                  chat: false
                  actionbar: false
                  title: false
                  sound: false
                  particle: false
                  bossbar: true
                """);
        assertEquals("tr", config.language());
        assertEquals(60, config.autosaveIntervalSeconds());
        assertEquals(10, config.playerLimit());
        assertEquals(4, config.regionLimit());
        assertFalse(config.hookAutoDetect());
        assertEquals("worldguard", config.hookProvider());
        assertEquals("worldguard", config.regionProvider());
        assertEquals(7, config.commandCooldownSeconds());
        assertEquals(2500.0, config.purchasePrice());
        assertTrue(config.isDebug());
        assertEquals(8, config.collectRadius());
        assertEquals(40, config.tickIntervalTicks());
        assertEquals("sqlite", config.storageType());
        assertTrue(config.taxEnabled());
        assertEquals("Bank", config.taxAccount());
        assertFalse(config.bstatsEnabled());
        assertEquals(12345, config.bstatsServiceId());
        assertFalse(config.chatNotifications());
        assertFalse(config.actionbarNotifications());
        assertFalse(config.titleNotifications());
        assertFalse(config.soundNotifications());
        assertFalse(config.particleNotifications());
        assertTrue(config.bossbarNotifications());
    }

    @Test
    void invalidProviderFallsBackToAutoForRegionProvider() {
        MainConfig config = load("""
                hooks:
                  provider: nonsense
                """);
        assertEquals("nonsense", config.hookProvider());
        assertEquals("auto", config.regionProvider());
    }

    @Test
    void moneyPriceAndInteractionHooksParse() {
        MainConfig config = load("""
                hooks:
                  money: playerpoints
                  price-source: ShopGUIPlus
                  interaction: citizens
                """);
        assertEquals("playerpoints", config.moneyHook());
        assertEquals("shopguiplus", config.priceSource());
        assertEquals("citizens", config.interactionHook());
        MainConfig invalid = load("""
                hooks:
                  money: nonsense
                """);
        assertEquals("auto", invalid.moneyHook());
    }

    @Test
    void blankLanguageFallsBackToEnglish() {
        assertEquals("en", load("language: '   '").language());
    }

    @Test
    void nonPositiveNumbersAreClamped() {
        MainConfig config = load("""
                autosave-interval-seconds: -5
                limits:
                  player: 0
                  region: -1
                farmer:
                  purchase-price: -100
                  collect-radius: -3
                  tick-interval-ticks: 0
                """);
        assertEquals(300, config.autosaveIntervalSeconds());
        assertEquals(1, config.playerLimit());
        assertEquals(1, config.regionLimit());
        assertEquals(0.0, config.purchasePrice());
        assertEquals(0, config.collectRadius());
        assertEquals(1, config.tickIntervalTicks());
    }

    @Test
    void emptyWorldListsEnableAllWorlds() {
        MainConfig config = load("""
                worlds:
                  enabled: []
                  disabled: []
                """);
        assertTrue(config.isWorldEnabled("world"));
        assertTrue(config.isWorldEnabled("world_nether"));
    }

    @Test
    void enabledWorldListRestrictsCaseInsensitively() {
        MainConfig config = load("""
                worlds:
                  enabled:
                    - world
                    - Survival
                """);
        assertTrue(config.isWorldEnabled("world"));
        assertTrue(config.isWorldEnabled("WORLD"));
        assertTrue(config.isWorldEnabled("survival"));
        assertFalse(config.isWorldEnabled("world_nether"));
        assertFalse(config.isWorldEnabled(""));
    }

    @Test
    void disabledWorldListBlocksCaseInsensitively() {
        MainConfig config = load("""
                worlds:
                  disabled:
                    - world_nether
                """);
        assertTrue(config.isWorldEnabled("world"));
        assertFalse(config.isWorldEnabled("world_nether"));
        assertFalse(config.isWorldEnabled("WORLD_NETHER"));
    }

    @Test
    void disabledWinsOverEnabled() {
        MainConfig config = load("""
                worlds:
                  enabled:
                    - world
                  disabled:
                    - world
                """);
        assertFalse(config.isWorldEnabled("world"));
    }
}
