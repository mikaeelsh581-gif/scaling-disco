package dev.stormduels.listeners;

import dev.stormduels.StormDuels;
import dev.stormduels.models.Match;
import dev.stormduels.nms.NMSUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.UUID;

public class PlayerConnectionListener implements Listener {

    private final StormDuels plugin;

    public PlayerConnectionListener(StormDuels plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        plugin.getDatabaseManager().loadPlayerStatsAsync(player.getUniqueId(), player.getName(), stats -> {
            if (player.isOnline()) {
                plugin.getLeaderboardManager().showAllHolograms(player);
            }
        });
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        plugin.getLeaderboardManager().showAllHolograms(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();

        NMSUtil.removeBossBar(player);
        plugin.getLeaderboardManager().hideAllHolograms(player);
        plugin.getQueueManager().leaveQueue(player, false);
        plugin.getMatchManager().removeDuelRequest(uuid);
        plugin.getSpectatorManager().stopSpectating(player, false);
        plugin.getTournamentManager().leaveTournament(player);

        Match match = plugin.getMatchManager().getMatch(uuid);
        if (match != null && match.getState() != Match.MatchState.ENDING) {
            String msg = plugin.getConfigManager().getMessage("match.forfeit").replace("%player%", player.getName());
            for (UUID id : match.getAllFighters()) {
                Player p = Bukkit.getPlayer(id);
                if (p != null) p.sendMessage(msg);
            }
            plugin.getMatchManager().handleElimination(match, player, true);
        }

        plugin.getDatabaseManager().removeCachedStats(uuid);
    }
}
