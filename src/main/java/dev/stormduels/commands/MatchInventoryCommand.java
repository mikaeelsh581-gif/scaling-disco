package dev.stormduels.commands;

import dev.stormduels.StormDuels;
import dev.stormduels.gui.PostMatchGUI;
import dev.stormduels.models.Match;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.UUID;

public class MatchInventoryCommand implements CommandExecutor {

    private final StormDuels plugin;

    public MatchInventoryCommand(StormDuels plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player) || args.length < 2) return true;
        Player player = (Player) sender;
        try {
            UUID matchId = UUID.fromString(args[0]);
            UUID targetId = UUID.fromString(args[1]);
            Match match = plugin.getMatchManager().getMatchById(matchId);
            if (match == null) return true;
            Match.PostMatchSnapshot snap = match.getSnapshots().get(targetId);
            if (snap != null) {
                new PostMatchGUI(plugin, snap).open(player);
            }
        } catch (IllegalArgumentException ignored) {
        }
        return true;
    }
}
