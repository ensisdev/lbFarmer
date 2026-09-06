package com.lbfarmer.hook.placeholder;

import com.lbfarmer.farmer.Farmer;
import com.lbfarmer.farmer.FarmerManager;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Own PlaceholderAPI expansion (%lbfarmer_*%). Registered only when
 * PlaceholderAPI is installed; the dependency is provided-scope.
 * Tags: stored, level, fullness, xp, farmers, earned,
 * top_earned_1..3, top_stored_1..3.
 */
public final class LbFarmerExpansion extends PlaceholderExpansion {
    private final FarmerManager farmers;

    public LbFarmerExpansion(FarmerManager farmers) {
        this.farmers = Objects.requireNonNull(farmers);
    }

    @Override public String getIdentifier() { return "lbfarmer"; }
    @Override public String getAuthor() { return "EnesCeylan"; }
    @Override public String getVersion() { return "1.0.0"; }
    @Override public boolean persist() { return true; }

    @Override
    public String onRequest(OfflinePlayer player, String params) {
        if (params == null) return "";
        String key = params.toLowerCase(Locale.ROOT);
        List<Farmer> owned = player == null ? List.of() : farmers.findByOwner(player.getUniqueId());
        Farmer first = owned.isEmpty() ? null : owned.get(0);
        return switch (key) {
            case "stored" -> first == null ? "0" : String.valueOf(first.totalAmount());
            case "level" -> first == null ? "0" : String.valueOf(first.getLevel().level());
            case "fullness" -> first == null ? "0" :
                    String.format(Locale.US, "%.0f", first.fullnessPercent());
            case "xp" -> first == null ? "0" :
                    String.format(Locale.US, "%.0f", first.getStoredXp());
            case "farmers" -> String.valueOf(farmers.snapshot().size());
            case "earned" -> String.format(Locale.US, "%.2f",
                    farmers.snapshot().stream().mapToDouble(Farmer::getTotalEarned).sum());
            default -> {
                if (key.startsWith("top_earned_")) {
                    int rank = parseRank(key, "top_earned_".length());
                    yield topName(Comparator.comparingDouble(Farmer::getTotalEarned), rank);
                }
                if (key.startsWith("top_stored_")) {
                    int rank = parseRank(key, "top_stored_".length());
                    yield topName(Comparator.comparingLong(Farmer::totalAmount), rank);
                }
                yield "";
            }
        };
    }

    private static int parseRank(String key, int from) {
        try {
            return Math.max(1, Integer.parseInt(key.substring(from)));
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    private String topName(Comparator<Farmer> comparator, int rank) {
        List<Farmer> sorted = farmers.snapshot().stream().sorted(comparator.reversed()).toList();
        if (rank > sorted.size()) return "-";
        Farmer f = sorted.get(rank - 1);
        Player online = Bukkit.getPlayer(f.getOwnerId());
        String name = online != null ? online.getName() : null;
        if (name == null) name = Bukkit.getOfflinePlayer(f.getOwnerId()).getName();
        if (name == null) return f.getId().toString().substring(0, 8);
        if (!f.getName().isBlank()) return f.getName();
        return name;
    }
}
