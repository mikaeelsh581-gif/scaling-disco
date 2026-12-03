package dev.stormduels.commands;

import dev.stormduels.StormDuels;
import dev.stormduels.gui.LeaderboardGUI;
import dev.stormduels.models.Kit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class LeaderboardCommand implements CommandExecutor {

    private final StormDuels plugin;

    public LeaderboardCommand(StormDuels plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(plugin.getConfigManager().getMessage("player-only"));
            return true;
        }
        Player player = (Player) sender;
        String kitName = args.length > 0 ? args[0] : "NoDebuff";
        Kit kit = plugin.getKitManager().getKit(kitName);
        if (kit == null) {
            player.sendMessage(plugin.getConfigManager().getMessage("kit-not-found").replace("%kit%", kitName));
            return true;
        }
        plugin.getDatabaseManager().fetchTop10Async(kit.getName(), entries -> {
            if (player.isOnline()) {
                new LeaderboardGUI(plugin, kit, entries).open(player);
            }
        });
        return true;
    }
}
