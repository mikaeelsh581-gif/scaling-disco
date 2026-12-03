package dev.stormduels.commands;

import dev.stormduels.StormDuels;
import dev.stormduels.gui.SpectateGUI;
import dev.stormduels.models.Match;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class SpectateCommand implements CommandExecutor {

    private final StormDuels plugin;

    public SpectateCommand(StormDuels plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(plugin.getConfigManager().getMessage("player-only"));
            return true;
        }
        Player player = (Player) sender;
        if (args.length == 0) {
            if (plugin.getSpectatorManager().isSpectating(player.getUniqueId())) {
                plugin.getSpectatorManager().stopSpectating(player, true);
                return true;
            }
            new SpectateGUI(plugin).open(player);
            return true;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target == null) {
            player.sendMessage(plugin.getConfigManager().getMessage("player-not-found").replace("%player%", args[0]));
            return true;
        }
        Match match = plugin.getMatchManager().getMatch(target.getUniqueId());
        if (match == null) {
            player.sendMessage(plugin.getConfigManager().getMessage("spectate.no-match").replace("%player%", target.getName()));
            return true;
        }
        plugin.getSpectatorManager().startSpectating(player, match);
        return true;
    }
}
