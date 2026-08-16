package com.lbfarmer.command;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** Supplies context-aware completion for /lbfarmer. */
public class LbFarmerTabCompleter implements TabCompleter {
    private final FarmerCommand command;

    public LbFarmerTabCompleter(FarmerCommand command) {
        this.command = command;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase();
            return this.command.names().stream()
                    .filter(name -> name.startsWith(prefix))
                    .toList();
        }
        return List.of();
    }
}