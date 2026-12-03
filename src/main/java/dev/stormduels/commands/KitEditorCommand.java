package dev.stormduels.commands;

import dev.stormduels.StormDuels;
import dev.stormduels.gui.KitEditorGUI;
import dev.stormduels.models.Kit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class KitEditorCommand implements CommandExecutor {

    private final StormDuels plugin;

    public KitEditorCommand(StormDuels plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(plugin.getConfigManager().getMessage("player-only"));
            return true;
        }
        Player player = (Player) sender;
        if (plugin.getMatchManager().isInMatch(player.getUniqueId())) {
            player.sendMessage(plugin.getConfigManager().getMessage("already-in-match"));
            return true;
        }
        if (args.length == 0) {
            player.sendMessage("§cUsage: /kiteditor <kit>");
            return true;
        }
        Kit kit = plugin.getKitManager().getKit(args[0]);
        if (kit == null) {
            player.sendMessage(plugin.getConfigManager().getMessage("kit-not-found").replace("%kit%", args[0]));
            return true;
        }
        new KitEditorGUI(plugin, player, kit).open(player);
        return true;
    }
}
