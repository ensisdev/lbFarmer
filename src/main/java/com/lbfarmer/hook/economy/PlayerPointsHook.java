package com.lbfarmer.hook.economy;

import com.lbfarmer.hook.ReflectiveAccess;
import org.bukkit.Bukkit;

import java.util.UUID;

/** Reflective PlayerPoints economy bridge (unavailable when the plugin is absent). */
public final class PlayerPointsHook implements EconomyHook {
    @Override public boolean isAvailable() {
        return Bukkit.getPluginManager().isPluginEnabled("PlayerPoints")
                && ReflectiveAccess.hasClass("org.black_ixx.playerpoints.PlayerPoints");
    }
    @Override public double getBalance(UUID playerId) {
        if (!isAvailable() || playerId == null) return 0.0D;
        try {
            Object plugin = Bukkit.getPluginManager().getPlugin("PlayerPoints");
            Object api = ReflectiveAccess.call(plugin, "getAPI", new Class<?>[0]);
            Object v = ReflectiveAccess.call(api, "look", new Class<?>[]{UUID.class}, playerId);
            return v instanceof Number n ? n.doubleValue() : 0.0D;
        } catch (Exception e) { return 0.0D; }
    }
    @Override public TransactionResult withdraw(UUID playerId, double amount) {
        if (!isAvailable() || playerId == null) return TransactionResult.failure(amount, 0, "unavailable");
        try {
            Object plugin = Bukkit.getPluginManager().getPlugin("PlayerPoints");
            Object api = ReflectiveAccess.call(plugin, "getAPI", new Class<?>[0]);
            Object ok = ReflectiveAccess.call(api, "take", new Class<?>[]{UUID.class, int.class}, playerId, (int) amount);
            boolean success = !(ok instanceof Boolean b) || b;
            return success ? TransactionResult.success(amount, getBalance(playerId), "")
                    : TransactionResult.failure(amount, getBalance(playerId), "take failed");
        } catch (Exception e) { return TransactionResult.failure(amount, 0, String.valueOf(e.getMessage())); }
    }
    @Override public TransactionResult deposit(UUID playerId, double amount) {
        if (!isAvailable() || playerId == null) return TransactionResult.failure(amount, 0, "unavailable");
        try {
            Object plugin = Bukkit.getPluginManager().getPlugin("PlayerPoints");
            Object api = ReflectiveAccess.call(plugin, "getAPI", new Class<?>[0]);
            Object ok = ReflectiveAccess.call(api, "give", new Class<?>[]{UUID.class, int.class}, playerId, (int) amount);
            boolean success = !(ok instanceof Boolean b) || b;
            return success ? TransactionResult.success(amount, getBalance(playerId), "")
                    : TransactionResult.failure(amount, getBalance(playerId), "give failed");
        } catch (Exception e) { return TransactionResult.failure(amount, 0, String.valueOf(e.getMessage())); }
    }
    public String providerName() { return "PlayerPoints"; }
}
