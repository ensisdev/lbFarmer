package com.lbfarmer.hook.price;

import com.lbfarmer.hook.ReflectiveAccess;
import org.bukkit.Bukkit;

import java.util.Objects;

/**
 * Reflective bridge to ShopGUIPlus / EconomyShopGUI / ExcellentShop.
 * No hard dependency: resolves the provider class at runtime and
 * delegates price lookups, falling back to the default hook.
 */
public final class ReflectivePriceHook implements PriceHook {
    private final String provider;
    private final DefaultPriceHook fallback;
    private final String className;
    private volatile boolean available;

    public ReflectivePriceHook(String provider, String className, DefaultPriceHook fallback) {
        this.provider = Objects.requireNonNull(provider);
        this.className = Objects.requireNonNull(className);
        this.fallback = Objects.requireNonNull(fallback);
        this.available = Bukkit.getPluginManager().getPlugin(provider) != null
                && ReflectiveAccess.hasClass(className);
    }

    @Override public String providerName() { return provider; }
    @Override public boolean isAvailable() {
        available = Bukkit.getPluginManager().getPlugin(provider) != null && ReflectiveAccess.hasClass(className);
        return available;
    }
    @Override public double price(String key) {
        if (!isAvailable()) return fallback.price(key);
        try {
            Object price = ReflectiveAccess.callStatic(className, "getPrice", new Class<?>[]{String.class}, key);
            if (price instanceof Number n && n.doubleValue() > 0) return n.doubleValue();
        } catch (Exception ignored) { }
        return fallback.price(key);
    }
    @Override public boolean sellable(String key) {
        if (!isAvailable()) return fallback.sellable(key);
        return price(key) > 0;
    }
}
