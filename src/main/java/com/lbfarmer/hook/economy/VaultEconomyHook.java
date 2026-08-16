package com.lbfarmer.hook.economy;

import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import java.util.Objects;
import java.util.UUID;

/** Implements guarded economy operations using the registered Vault service. */
public final class VaultEconomyHook implements EconomyHook {
    private final Economy economy;
    public VaultEconomyHook(Economy economy) { this.economy = Objects.requireNonNull(economy, "economy"); }
    @Override public boolean isAvailable() { return economy.isEnabled(); }
    @Override public double getBalance(UUID playerId) {
        if (playerId == null || !isAvailable()) return 0.0D;
        double balance = economy.getBalance(player(playerId));
        return Double.isFinite(balance) ? balance : 0.0D;
    }
    @Override public TransactionResult withdraw(UUID playerId, double amount) { return transact(playerId, amount, true); }
    @Override public TransactionResult deposit(UUID playerId, double amount) { return transact(playerId, amount, false); }
    private TransactionResult transact(UUID id, double amount, boolean withdrawal) {
        if (id == null) return TransactionResult.failure(amount, 0.0D, "Player id is required");
        if (!Double.isFinite(amount) || amount < 0.0D) return TransactionResult.failure(amount, getBalance(id), "Amount must be finite and nonnegative");
        if (!isAvailable()) return TransactionResult.failure(amount, 0.0D, "Vault economy provider is unavailable");
        OfflinePlayer player = player(id);
        EconomyResponse response = withdrawal ? economy.withdrawPlayer(player, amount) : economy.depositPlayer(player, amount);
        if (response == null) return TransactionResult.failure(amount, getBalance(id), "Economy provider returned no response");
        double balance = Double.isFinite(response.balance) ? response.balance : getBalance(id);
        return response.transactionSuccess() ? TransactionResult.success(amount, balance, response.errorMessage)
                : TransactionResult.failure(amount, balance, response.errorMessage);
    }
    private OfflinePlayer player(UUID id) { return Bukkit.getOfflinePlayer(id); }
}
