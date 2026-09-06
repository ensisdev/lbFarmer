package com.lbfarmer.farmer;

import com.lbfarmer.config.ConversionConfig;
import com.lbfarmer.hook.economy.EconomyHook;
import com.lbfarmer.util.CooldownService;
import com.lbfarmer.util.MessageUtil;
import com.lbfarmer.util.RequirementEvaluator;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/** Executes stock conversions with atomic take/produce semantics. */
public final class ConversionService {
    private final ConversionConfig conversions;
    private final EconomyHook economy;
    private final CooldownService cooldowns;

    public ConversionService(ConversionConfig conversions, EconomyHook economy, CooldownService cooldowns) {
        this.conversions = Objects.requireNonNull(conversions);
        this.economy = Objects.requireNonNull(economy);
        this.cooldowns = cooldowns;
    }

    public record Result(boolean ok, String messageKey, Map<String, Object> values) { }

    public Result convert(Player player, Farmer farmer, String conversionId, boolean all) {
        if (player == null || farmer == null) return new Result(false, "conversion.invalid", Map.of());
        ConversionConfig.Conversion conversion = conversions.get(conversionId);
        if (conversion == null) return new Result(false, "conversion.unknown", Map.of());
        boolean bulk = all && !conversion.type().equals("SINGLE");
        if (all && conversion.type().equals("SINGLE")) bulk = false;
        if (!all && conversion.type().equals("ALL")) bulk = true;

        if (cooldowns != null && conversion.cooldownSeconds() > 0) {
            String action = "conversion:" + conversion.id();
            if (!cooldowns.tryUse(player.getUniqueId(), action))
                return new Result(false, "conversion.cooldown",
                        Map.of("seconds", cooldowns.remaining(player.getUniqueId(), action)));
        }

        int times = bulk ? Integer.MAX_VALUE : 1;
        for (ConversionConfig.StackReq input : conversion.inputs()) {
            long have = farmer.amount(input.material());
            if (have < input.amount())
                return new Result(false, "conversion.inputs", Map.of("id", conversion.id()));
            times = Math.min(times, (int) Math.min(Integer.MAX_VALUE, have / input.amount()));
        }
        if (times <= 0) return new Result(false, "conversion.inputs", Map.of("id", conversion.id()));

        Map<String, com.lbfarmer.config.ProductConfig.Requirement> reqs = new LinkedHashMap<>();
        conversion.placeholders().forEach((key, value) -> reqs.put(key,
                new com.lbfarmer.config.ProductConfig.Requirement(
                        value.display(), value.condition(), value.requiredOutput())));
        List<RequirementEvaluator.Failure> failures = RequirementEvaluator.unmet(player, reqs);
        if (!failures.isEmpty())
            return new Result(false, "conversion.requirements",
                    Map.of("requirement", String.valueOf(failures.get(0).display())));

        double fee = conversion.staticPrice() ? conversion.price() : conversion.price() * times;
        if (fee > 0 && !economy.withdraw(player.getUniqueId(), fee).successful())
            return new Result(false, "conversion.funds",
                    Map.of("price", String.format(Locale.US, "%.2f", fee)));

        Map<String, Long> requested = new LinkedHashMap<>();
        for (ConversionConfig.StackReq input : conversion.inputs())
            requested.put(input.material(), (long) input.amount() * times);
        Map<String, Long> taken = farmer.takeStock(requested);
        long takenTotal = taken.values().stream().mapToLong(Long::longValue).sum();
        long expectedTotal = requested.values().stream().mapToLong(Long::longValue).sum();
        if (takenTotal < expectedTotal) {
            farmer.restoreStock(taken);
            if (fee > 0) economy.deposit(player.getUniqueId(), fee);
            return new Result(false, "conversion.inputs", Map.of("id", conversion.id()));
        }

        Map<String, Long> produced = new LinkedHashMap<>();
        for (ConversionConfig.StackReq output : conversion.outputs())
            produced.merge(output.material(), (long) output.amount() * times, Long::sum);
        List<String> overflowed = new ArrayList<>();
        for (Map.Entry<String, Long> entry : produced.entrySet()) {
            long room = Math.max(0, farmer.getLevel().capacity() - farmer.totalAmount());
            long accepted = Math.min(room, entry.getValue());
            if (accepted > 0) farmer.addStock(entry.getKey(), accepted);
            if (accepted < entry.getValue()) overflowed.add(entry.getKey());
        }
        if (!overflowed.isEmpty()) {
            farmer.restoreStock(taken);
            for (Map.Entry<String, Long> entry : produced.entrySet())
                farmer.removeStock(entry.getKey(), entry.getValue());
            if (fee > 0) economy.deposit(player.getUniqueId(), fee);
            return new Result(false, "conversion.space", Map.of("id", conversion.id()));
        }

        runCommands(player, conversion.playerCommands(), false);
        runCommands(player, conversion.consoleCommands(), true);
        double payout = conversion.money() * times;
        if (payout > 0) economy.deposit(player.getUniqueId(), payout);
        for (String message : conversion.messages()) {
            if (message == null || message.isBlank()) continue;
            player.sendMessage(MessageUtil.prefixed(
                    MessageUtil.applyPlaceholders(player, message), Map.of()));
        }
        farmer.addLog(FarmerLog.now(player.getUniqueId(), FarmerLog.LogType.SALE,
                "convert " + conversion.id() + " x" + times));
        farmer.markDirty();
        return new Result(true, "conversion.success",
                Map.of("id", conversion.id(), "times", times));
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
