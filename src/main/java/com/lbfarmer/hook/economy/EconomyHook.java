package com.lbfarmer.hook.economy;

import java.util.UUID;

/** Provides guarded economy operations independently of the active provider. */
public interface EconomyHook {
    boolean isAvailable();
    double getBalance(UUID playerId);
    TransactionResult withdraw(UUID playerId, double amount);
    TransactionResult deposit(UUID playerId, double amount);

    record TransactionResult(boolean successful, double amount, double balance, String message) {
        public static TransactionResult failure(double amount, double balance, String message) {
            return new TransactionResult(false, amount, balance, message == null ? "Economy transaction failed" : message);
        }
        public static TransactionResult success(double amount, double balance, String message) {
            return new TransactionResult(true, amount, balance, message == null ? "" : message);
        }
    }
}
