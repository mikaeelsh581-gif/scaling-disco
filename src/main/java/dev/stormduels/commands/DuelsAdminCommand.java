package dev.stormduels.commands;

import dev.stormduels.StormDuels;
import dev.stormduels.models.Arena;
import dev.stormduels.models.Kit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class DuelsAdminCommand implements CommandExecutor {

    private final StormDuels plugin;

    public DuelsAdminCommand(StormDuels plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!sender.hasPermission("stormduels.admin")) {
            sender.sendMessage(plugin.getConfigManager().getMessage("no-permission"));
            return true;
        }
        if (args.length == 0) {
            sender.sendMessage("§b/duels <createarena|setpos1|setpos2|setspawn1|setspawn2|setspec|setkit|enable|disable|setleaderboard|reload>");
            return true;
        }

        if ("reload".equalsIgnoreCase(args[0])) {
            plugin.getConfigManager().loadAll();
            plugin.getKitManager().loadKits();
            plugin.getArenaManager().loadArenas();
            sender.sendMessage("§aReloaded StormDuels configurations.");
            return true;
        }

        if (!(sender instanceof Player)) {
            sender.sendMessage(plugin.getConfigManager().getMessage("player-only"));
            return true;
        }
        Player player = (Player) sender;

        if ("setleaderboard".equalsIgnoreCase(args[0]) && args.length >= 2) {
            Kit kit = plugin.getKitManager().getKit(args[1]);
            if (kit == null) {
                player.sendMessage(plugin.getConfigManager().getMessage("kit-not-found").replace("%kit%", args[1]));
                return true;
            }
            plugin.getLeaderboardManager().createHologram(kit.getName(), player.getLocation());
            player.sendMessage(plugin.getConfigManager().getMessage("leaderboard.hologram-set")
                    .replace("%kit%", kit.getDisplayName()));
            return true;
        }

        if (args.length < 2) {
            player.sendMessage("§cSpecify an arena name.");
            return true;
        }
        String arenaName = args[1];
        if ("createarena".equalsIgnoreCase(args[0])) {
            Arena arena = new Arena(arenaName);
            plugin.getArenaManager().saveArena(arena);
            player.sendMessage("§aCreated arena §e" + arenaName);
            return true;
        }

        Arena arena = plugin.getArenaManager().getArena(arenaName);
        if (arena == null) {
            player.sendMessage("§cArena not found: " + arenaName);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "setpos1": arena.setPos1(player.getLocation()); break;
            case "setpos2": arena.setPos2(player.getLocation()); break;
            case "setspawn1": arena.setSpawn1(player.getLocation()); break;
            case "setspawn2": arena.setSpawn2(player.getLocation()); break;
            case "setspec": arena.setSpectatorSpawn(player.getLocation()); break;
            case "setkit":
                if (args.length >= 3) arena.setKitType(args[2]);
                break;
            case "enable": arena.setEnabled(true); break;
            case "disable": arena.setEnabled(false); break;
            default:
                player.sendMessage("§cUnknown subcommand.");
                return true;
        }
        plugin.getArenaManager().saveArena(arena);
        player.sendMessage("§aUpdated arena §e" + arena.getName() + "§a.");
        return true;
    }
}
