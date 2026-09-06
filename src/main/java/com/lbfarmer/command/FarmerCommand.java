package com.lbfarmer.command;

import com.lbfarmer.LbFarmerPlugin;
import com.lbfarmer.command.subcommand.AdminSubCommand;
import com.lbfarmer.command.subcommand.BuySubCommand;
import com.lbfarmer.command.subcommand.EggSubCommand;
import com.lbfarmer.command.subcommand.GiveSubCommand;
import com.lbfarmer.command.subcommand.InfoSubCommand;
import com.lbfarmer.command.subcommand.InviteSubCommand;
import com.lbfarmer.command.subcommand.ManageSubCommand;
import com.lbfarmer.command.subcommand.ReloadSubCommand;
import com.lbfarmer.command.subcommand.RemoveSubCommand;
import com.lbfarmer.command.subcommand.SellSubCommand;
import com.lbfarmer.command.subcommand.StatsSubCommand;
import com.lbfarmer.command.subcommand.SubCommand;
import com.lbfarmer.command.subcommand.TopSubCommand;
import com.lbfarmer.command.subcommand.VoucherSubCommand;
import com.lbfarmer.util.MessageUtil;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/** Dispatches the root /lbfarmer command to registered subcommands. */
public class FarmerCommand implements CommandExecutor {
    private final Map<String, SubCommand> subcommands = new LinkedHashMap<>();

    public FarmerCommand() {
        register(new BuySubCommand());
        register(new ManageSubCommand());
        register(new InfoSubCommand());
        register(new ReloadSubCommand());
        register(new TopSubCommand());
        register(new AdminSubCommand());
        register(new GiveSubCommand());
        register(new VoucherSubCommand());
        register(new EggSubCommand());
        register(new SellSubCommand());
        register(new RemoveSubCommand());
        register(new StatsSubCommand());
        register(new InviteSubCommand());
    }

    private void register(SubCommand subcommand) {
        subcommands.put(subcommand.name(), subcommand);
    }

    /** Registers an additional subcommand (used for ported admin commands). */
    public void registerExternal(SubCommand subcommand) {
        register(subcommand);
    }

    /** Available subcommand names for tab completion. */
    public Collection<String> names() {
        return subcommands.keySet();
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(MessageUtil.prefixed("<red>Specify a subcommand: buy, manage, info, reload.</red>", Map.of()));
                return true;
            }
            if (!player.hasPermission("lbfarmer.use")) {
                player.sendMessage(MessageUtil.prefixed(LbFarmerPlugin.getInstance().configs().lang().get("general.no-permission"), Map.of()));
                return true;
            }
            var plugin = LbFarmerPlugin.getInstance();
            var owned = plugin.farmers().findByOwner(player.getUniqueId());
            if (owned.isEmpty()) {
                plugin.gui().openBuy(player);
            } else {
                plugin.gui().openMain(player, owned.get(0));
            }
            return true;
        }
        SubCommand subcommand = subcommands.get(args[0].toLowerCase());
        if (subcommand == null) {
            sender.sendMessage(MessageUtil.prefixed("<red>Unknown subcommand. Use: buy, manage, info, reload.</red>", Map.of()));
            return true;
        }
        String[] rest = new String[args.length - 1];
        System.arraycopy(args, 1, rest, 0, rest.length);
        return subcommand.execute(sender, rest);
    }
}