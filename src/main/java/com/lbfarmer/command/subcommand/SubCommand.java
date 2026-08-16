package com.lbfarmer.command.subcommand;

import org.bukkit.command.CommandSender;
import java.util.List;

/** Contract implemented by each /lbfarmer subcommand. */
public interface SubCommand {
    /** Returns the subcommand name (lowercase). */
    default String name(){return getClass().getSimpleName().replace("SubCommand","").toLowerCase(java.util.Locale.ROOT);}

    /** Executes the subcommand. */
    boolean execute(CommandSender sender, String[] args);

    /** Returns tab completion suggestions. */
    List<String> tabComplete(CommandSender sender, String[] args);
}
