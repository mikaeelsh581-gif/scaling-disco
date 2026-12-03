package dev.stormduels.commands;

import dev.stormduels.StormDuels;
import dev.stormduels.models.Arena;
import dev.stormduels.models.DuelRequest;
import dev.stormduels.models.Kit;
import dev.stormduels.models.Match;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collections;

public class DuelCommand implements CommandExecutor {

    private final StormDuels plugin;

    public DuelCommand(StormDuels plugin) {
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
            player.sendMessage("§cUsage: /duel <player|accept|deny> [kit]");
            return true;
        }

        if ("accept".equalsIgnoreCase(args[0]) && args.length >= 2) {
            handleAccept(player, args[1]);
            return true;
        }
        if ("deny".equalsIgnoreCase(args[0]) && args.length >= 2) {
            handleDeny(player, args[1]);
            return true;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target == null || !target.isOnline()) {
            player.sendMessage(plugin.getConfigManager().getMessage("player-not-found").replace("%player%", args[0]));
            return true;
        }
        if (target.equals(player)) {
            player.sendMessage(plugin.getConfigManager().getMessage("duel.self"));
            return true;
        }
        if (plugin.getMatchManager().isInMatch(player.getUniqueId())) {
            player.sendMessage(plugin.getConfigManager().getMessage("already-in-match"));
            return true;
        }
        if (plugin.getMatchManager().isInMatch(target.getUniqueId())) {
            player.sendMessage(plugin.getConfigManager().getMessage("target-busy").replace("%player%", target.getName()));
            return true;
        }

        String kitName = args.length >= 2 ? args[1] : "NoDebuff";
        Kit kit = plugin.getKitManager().getKit(kitName);
        if (kit == null) {
            player.sendMessage(plugin.getConfigManager().getMessage("kit-not-found").replace("%kit%", kitName));
            return true;
        }

        plugin.getMatchManager().sendDuelRequest(player, target, kit);
        return true;
    }

    private void handleAccept(Player target, String senderName) {
        DuelRequest req = plugin.getMatchManager().getDuelRequest(target.getUniqueId());
        Player sender = Bukkit.getPlayer(senderName);
        if (req == null || sender == null || !req.getSender().equals(sender.getUniqueId())) {
            target.sendMessage(plugin.getConfigManager().getMessage("duel.no-request").replace("%player%", senderName));
            return;
        }
        plugin.getMatchManager().removeDuelRequest(target.getUniqueId());

        if (plugin.getMatchManager().isInMatch(sender.getUniqueId()) || plugin.getMatchManager().isInMatch(target.getUniqueId())) {
            target.sendMessage(plugin.getConfigManager().getMessage("target-busy").replace("%player%", sender.getName()));
            return;
        }
        Kit kit = plugin.getKitManager().getKit(req.getKitName());
        Arena arena = plugin.getArenaManager().findAvailableArena(kit.getName());
        if (arena == null) {
            target.sendMessage(plugin.getConfigManager().getMessage("no-arena-available").replace("%kit%", kit.getDisplayName()));
            return;
        }
        target.sendMessage(plugin.getConfigManager().getMessage("duel.accepted"));
        sender.sendMessage(plugin.getConfigManager().getMessage("duel.accepted"));
        plugin.getMatchManager().startMatch(arena, kit, false, Match.MatchType.ONE_VS_ONE,
                Collections.singletonList(sender.getUniqueId()),
                Collections.singletonList(target.getUniqueId()));
    }

    private void handleDeny(Player target, String senderName) {
        DuelRequest req = plugin.getMatchManager().getDuelRequest(target.getUniqueId());
        Player sender = Bukkit.getPlayer(senderName);
        if (req == null || (sender != null && !req.getSender().equals(sender.getUniqueId()))) {
            target.sendMessage(plugin.getConfigManager().getMessage("duel.no-request").replace("%player%", senderName));
            return;
        }
        plugin.getMatchManager().removeDuelRequest(target.getUniqueId());
        target.sendMessage(plugin.getConfigManager().getMessage("duel.denied-target").replace("%sender%", senderName));
        if (sender != null) {
            sender.sendMessage(plugin.getConfigManager().getMessage("duel.denied-sender").replace("%target%", target.getName()));
        }
    }
}
