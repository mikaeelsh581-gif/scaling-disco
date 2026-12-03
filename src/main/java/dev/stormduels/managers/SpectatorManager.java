package dev.stormduels.managers;

import dev.stormduels.StormDuels;
import dev.stormduels.models.Match;
import dev.stormduels.utils.ItemBuilder;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class SpectatorManager {

    private final StormDuels plugin;
    private final Map<UUID, Match> spectating = new ConcurrentHashMap<>();

    public SpectatorManager(StormDuels plugin) {
        this.plugin = plugin;
    }

    public void startSpectating(Player spectator, Match match) {
        if (plugin.getMatchManager().isInMatch(spectator.getUniqueId())) {
            spectator.sendMessage(plugin.getConfigManager().getMessage("already-in-match"));
            return;
        }
        if (spectating.containsKey(spectator.getUniqueId())) {
            stopSpectating(spectator, false);
        }

        plugin.getQueueManager().leaveQueue(spectator, false);
        spectating.put(spectator.getUniqueId(), match);
        match.getSpectators().add(spectator.getUniqueId());

        spectator.getInventory().clear();
        spectator.getInventory().setArmorContents(null);
        spectator.setGameMode(GameMode.ADVENTURE);
        spectator.setAllowFlight(true);
        spectator.setFlying(true);
        spectator.getInventory().setItem(8, new ItemBuilder(Material.BED)
                .name(plugin.getConfigManager().getRawMessage("spectate.leave-item"))
                .build());
        spectator.updateInventory();
        spectator.teleport(match.getArena().getSpectatorSpawn());

        for (UUID fighterId : match.getAllFighters()) {
            Player fighter = Bukkit.getPlayer(fighterId);
            if (fighter != null) {
                fighter.hidePlayer(spectator);
                spectator.showPlayer(fighter);
            }
        }

        String targetName = Bukkit.getOfflinePlayer(match.getTeam1().get(0)).getName();
        spectator.sendMessage(plugin.getConfigManager().getMessage("spectate.started")
                .replace("%player%", targetName)
                .replace("%kit%", match.getKit().getDisplayName()));
    }

    public void stopSpectating(Player spectator, boolean notify) {
        Match match = spectating.remove(spectator.getUniqueId());
        if (match == null) return;
        match.getSpectators().remove(spectator.getUniqueId());

        for (Player online : Bukkit.getOnlinePlayers()) {
            online.showPlayer(spectator);
        }
        plugin.getMatchManager().resetToLobby(spectator);
        if (notify) {
            spectator.sendMessage(plugin.getConfigManager().getMessage("spectate.stopped"));
        }
    }

    public boolean isSpectating(UUID uuid) {
        return spectating.containsKey(uuid);
    }

    public Match getSpectatingMatch(UUID uuid) {
        return spectating.get(uuid);
    }
}
