package dev.stormduels.managers;

import dev.stormduels.StormDuels;
import dev.stormduels.models.Arena;
import dev.stormduels.models.Kit;
import dev.stormduels.models.Match;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class QueueManager {

    public static class QueueEntry {
        private final UUID playerUuid;
        private final String kitName;
        private final boolean ranked;
        private final boolean twoVsTwo;

        public QueueEntry(UUID playerUuid, String kitName, boolean ranked, boolean twoVsTwo) {
            this.playerUuid = playerUuid;
            this.kitName = kitName;
            this.ranked = ranked;
            this.twoVsTwo = twoVsTwo;
        }

        public UUID getPlayerUuid() { return playerUuid; }
        public String getKitName() { return kitName; }
        public boolean isRanked() { return ranked; }
        public boolean isTwoVsTwo() { return twoVsTwo; }
    }

    private final StormDuels plugin;
    private final Map<UUID, QueueEntry> playerQueues = new ConcurrentHashMap<>();

    public QueueManager(StormDuels plugin) {
        this.plugin = plugin;
    }

    public void joinQueue(Player player, Kit kit, boolean ranked, boolean twoVsTwo) {
        if (plugin.getMatchManager().isInMatch(player.getUniqueId())) {
            player.sendMessage(plugin.getConfigManager().getMessage("already-in-match"));
            return;
        }
        if (playerQueues.containsKey(player.getUniqueId())) {
            player.sendMessage(plugin.getConfigManager().getMessage("queue.already-queued"));
            return;
        }

        QueueEntry entry = new QueueEntry(player.getUniqueId(), kit.getName(), ranked, twoVsTwo);
        playerQueues.put(player.getUniqueId(), entry);
        String type = (ranked ? "Ranked " : "Unranked ") + (twoVsTwo ? "2v2" : "1v1");
        player.sendMessage(plugin.getConfigManager().getMessage("queue.joined")
                .replace("%type%", type)
                .replace("%kit%", kit.getDisplayName()));

        tryMatchmake(kit, ranked, twoVsTwo);
    }

    public void leaveQueue(Player player, boolean notify) {
        if (player == null) return;
        QueueEntry removed = playerQueues.remove(player.getUniqueId());
        if (removed != null && notify) {
            Kit kit = plugin.getKitManager().getKit(removed.getKitName());
            String kitName = kit != null ? kit.getDisplayName() : removed.getKitName();
            player.sendMessage(plugin.getConfigManager().getMessage("queue.left").replace("%kit%", kitName));
        }
    }

    public boolean isQueued(UUID uuid) {
        return playerQueues.containsKey(uuid);
    }

    public int getQueueCount(String kitName, boolean ranked, boolean twoVsTwo) {
        int count = 0;
        for (QueueEntry entry : playerQueues.values()) {
            if (entry.getKitName().equalsIgnoreCase(kitName)
                    && entry.isRanked() == ranked
                    && entry.isTwoVsTwo() == twoVsTwo) {
                count++;
            }
        }
        return count;
    }

    private void tryMatchmake(Kit kit, boolean ranked, boolean twoVsTwo) {
        List<QueueEntry> pool = new ArrayList<>();
        for (QueueEntry entry : playerQueues.values()) {
            if (entry.getKitName().equalsIgnoreCase(kit.getName())
                    && entry.isRanked() == ranked
                    && entry.isTwoVsTwo() == twoVsTwo) {
                pool.add(entry);
            }
        }

        int needed = twoVsTwo ? 4 : 2;
        if (pool.size() < needed) return;

        Arena arena = plugin.getArenaManager().findAvailableArena(kit.getName());
        if (arena == null) {
            for (int i = 0; i < needed; i++) {
                Player p = Bukkit.getPlayer(pool.get(i).getPlayerUuid());
                if (p != null) {
                    p.sendMessage(plugin.getConfigManager().getMessage("no-arena-available")
                            .replace("%kit%", kit.getDisplayName()));
                }
            }
            return;
        }

        List<UUID> team1 = new ArrayList<>();
        List<UUID> team2 = new ArrayList<>();
        for (int i = 0; i < needed; i++) {
            UUID id = pool.get(i).getPlayerUuid();
            playerQueues.remove(id);
            if (i < needed / 2) team1.add(id);
            else team2.add(id);
        }

        Match.MatchType type = twoVsTwo ? Match.MatchType.TWO_VS_TWO : Match.MatchType.ONE_VS_ONE;
        plugin.getMatchManager().startMatch(arena, kit, ranked, type, team1, team2);
    }

    public void clearAll() {
        playerQueues.clear();
    }
}
