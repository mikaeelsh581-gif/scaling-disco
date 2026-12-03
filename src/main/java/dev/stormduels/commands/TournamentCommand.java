package dev.stormduels.commands;

import dev.stormduels.StormDuels;
import dev.stormduels.models.Kit;
import dev.stormduels.models.Tournament;
import dev.stormduels.utils.ColorUtil;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class TournamentCommand implements CommandExecutor {

    private final StormDuels plugin;

    public TournamentCommand(StormDuels plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage("§cUsage: /tournament <join|leave|bracket|start|cancel>");
            return true;
        }

        String sub = args[0].toLowerCase();
        if ("start".equals(sub)) {
            if (!sender.hasPermission("stormduels.tournament.start")) {
                sender.sendMessage(plugin.getConfigManager().getMessage("no-permission"));
                return true;
            }
            if (args.length < 3) {
                sender.sendMessage("§cUsage: /tournament start <kit> <maxPlayers>");
                return true;
            }
            if (plugin.getTournamentManager().getCurrentTournament() != null) {
                sender.sendMessage(plugin.getConfigManager().getMessage("tournament.already-running"));
                return true;
            }
            Kit kit = plugin.getKitManager().getKit(args[1]);
            if (kit == null) {
                sender.sendMessage(plugin.getConfigManager().getMessage("kit-not-found").replace("%kit%", args[1]));
                return true;
            }
            int max = Math.max(2, Integer.parseInt(args[2]));
            plugin.getTournamentManager().startTournament(kit, max);
            return true;
        }

        if ("cancel".equals(sub)) {
            if (!sender.hasPermission("stormduels.tournament.start")) {
                sender.sendMessage(plugin.getConfigManager().getMessage("no-permission"));
                return true;
            }
            plugin.getTournamentManager().cancelTournament();
            return true;
        }

        if ("bracket".equals(sub)) {
            Tournament t = plugin.getTournamentManager().getCurrentTournament();
            if (t == null) {
                sender.sendMessage(plugin.getConfigManager().getMessage("tournament.not-running"));
                return true;
            }
            sender.sendMessage(ColorUtil.color("&b&lTournament Bracket &7(Round " + t.getCurrentRound() + ")"));
            for (String line : t.getBracketSummary()) {
                sender.sendMessage(ColorUtil.color(" &8- " + line));
            }
            return true;
        }

        if (!(sender instanceof Player)) {
            sender.sendMessage(plugin.getConfigManager().getMessage("player-only"));
            return true;
        }
        Player player = (Player) sender;
        if ("join".equals(sub)) {
            plugin.getTournamentManager().joinTournament(player);
        } else if ("leave".equals(sub)) {
            plugin.getTournamentManager().leaveTournament(player);
        }
        return true;
    }
}
