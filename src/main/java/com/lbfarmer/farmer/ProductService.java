package com.lbfarmer.farmer;

import com.lbfarmer.config.ProductConfig;
import com.lbfarmer.hook.economy.EconomyHook;
import com.lbfarmer.util.MessageUtil;
import com.lbfarmer.util.RequirementEvaluator;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/** Per-product upgrade boundary: requirements, payment, level-up, commands. */
public final class ProductService {
    private final ProductConfig products;
    private final EconomyHook economy;

    public ProductService(ProductConfig products, EconomyHook economy) {
        this.products = products;
        this.economy = Objects.requireNonNull(economy);
    }

    public record UpgradeResult(boolean ok, String messageKey, Map<String, Object> values, int level) {
        public static UpgradeResult ok(int level, String key, double price) {
            return new UpgradeResult(true, key, Map.of("level", level,
                    "price", String.format(Locale.US, "%.2f", price)), level);
        }

        public static UpgradeResult fail(String messageKey, Map<String, Object> values) {
            return new UpgradeResult(false, messageKey, values, -1);
        }
    }

    public UpgradeResult upgrade(Player player, Farmer farmer, String productKey) {
        if (player == null || farmer == null || productKey == null)
            return UpgradeResult.fail("product.invalid", Map.of());
        String key = ProductConfig.normalize(productKey);
        ProductConfig.Product product = products.product(key);
        if (product == null) return UpgradeResult.fail("product.unknown", Map.of("product", key));
        int current = farmer.productLevel(key);
        int next = current + 1;
        ProductConfig.ProductLevel level = product.level(next);
        if (level == null) level = products.defaultLevel(next);
        if (level == null || (level.price() <= 0 && level.capacity() <= 0))
            return UpgradeResult.fail("product.maxed", Map.of("product", key));
        List<RequirementEvaluator.Failure> failures =
                RequirementEvaluator.unmet(player, level.requirements());
        if (!failures.isEmpty()) {
            String display = failures.get(0).display();
            return UpgradeResult.fail("product.requirements",
                    Map.of("product", key, "requirement", display == null ? "" : display));
        }
        double discount = SellService.upgradeDiscount(player);
        double price = Math.max(0, level.price() * (1 - discount));
        if (price > 0) {
            EconomyHook.TransactionResult debit = economy.withdraw(player.getUniqueId(), price);
            if (!debit.successful())
                return UpgradeResult.fail("product.funds",
                        Map.of("product", key, "price", String.format(Locale.US, "%.2f", price)));
        }
        farmer.setProductLevel(key, next);
        runCommands(player, products.upgradeCommands(key, next, false), false);
        runCommands(player, products.upgradeCommands(key, next, true), true);
        farmer.addLog(FarmerLog.now(player.getUniqueId(), FarmerLog.LogType.PRODUCT_UPGRADE,
                key + " -> " + next));
        return UpgradeResult.ok(next, "product.upgraded", price);
    }

    private void runCommands(Player player, List<String> commands, boolean console) {
        if (commands == null) return;
        for (String raw : commands) {
            if (raw == null || raw.isBlank()) continue;
            String resolved = MessageUtil.applyPlaceholders(player, raw)
                    .replace("{player}", player.getName());
            if (console) Bukkit.dispatchCommand(Bukkit.getConsoleSender(), resolved);
            else player.performCommand(resolved);
        }
    }
}
