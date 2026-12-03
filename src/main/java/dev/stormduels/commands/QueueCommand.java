package dev.stormduels.commands;

import dev.stormduels.StormDuels;
import dev.stormduels.gui.QueueGUI;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class QueueCommand implements CommandExecutor {

    private final StormDuels plugin;

    public QueueCommand(StormDuels plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(plugin.getConfigManager().getMessage("player-only"));
            return true;
        }
        Player player = (Player) sender;
        if (plugin.getQueueManager().isQueued(player.getUniqueId())) {
            plugin.getQueueManager().leaveQueue(player, true);
            return true;
        }
        boolean ranked = args.length > 0 && "ranked".equalsIgnoreCase(args[0]);
        new QueueGUI(plugin, ranked, false).open(player);
        return true;
    }
}
