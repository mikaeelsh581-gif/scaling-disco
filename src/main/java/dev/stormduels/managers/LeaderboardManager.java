package dev.stormduels.managers;

import dev.stormduels.StormDuels;
import dev.stormduels.database.DatabaseManager;
import dev.stormduels.models.HologramData;
import dev.stormduels.nms.NMSUtil;
import dev.stormduels.utils.ColorUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class LeaderboardManager {

    private final StormDuels plugin;
    private final Map<String, HologramData> holograms = new ConcurrentHashMap<>();
    private final Map<String, List<DatabaseManager.LeaderboardEntry>> cachedTop10 = new ConcurrentHashMap<>();
    private BukkitTask refreshTask;

    public LeaderboardManager(StormDuels plugin) {
        this.plugin = plugin;
    }

    public void loadHolograms() {
        holograms.clear();
        FileConfiguration cfg = plugin.getConfigManager().getLeaderboardsConfig();
        ConfigurationSection sec = cfg.getConfigurationSection("holograms");
        if (sec != null) {
            for (String id : sec.getKeys(false)) {
                String kit = cfg.getString("holograms." + id + ".kit");
                World world = Bukkit.getWorld(cfg.getString("holograms." + id + ".world", "world"));
                if (world == null) continue;
                Location loc = new Location(
                        world,
                        cfg.getDouble("holograms." + id + ".x"),
                        cfg.getDouble("holograms." + id + ".y"),
                        cfg.getDouble("holograms." + id + ".z")
                );
                holograms.put(id, new HologramData(id, kit, loc));
            }
        }

        int interval = plugin.getConfig().getInt("leaderboard.refresh-interval-seconds", 30);
        refreshTask = new BukkitRunnable() {
            @Override
            public void run() {
                refreshAllData();
            }
        }.runTaskTimer(plugin, 20L, interval * 20L);
    }

    public void createHologram(String kitName, Location loc) {
        String id = kitName.toLowerCase() + "_" + System.currentTimeMillis();
        HologramData data = new HologramData(id, kitName, loc);
        holograms.put(id, data);

        FileConfiguration cfg = plugin.getConfigManager().getLeaderboardsConfig();
        String path = "holograms." + id + ".";
        cfg.set(path + "kit", kitName);
        cfg.set(path + "world", loc.getWorld().getName());
        cfg.set(path + "x", loc.getX());
        cfg.set(path + "y", loc.getY());
        cfg.set(path + "z", loc.getZ());
        plugin.getConfigManager().saveLeaderboards();

        plugin.getDatabaseManager().fetchTop10Async(kitName, entries -> {
            cachedTop10.put(kitName.toLowerCase(), entries);
            for (Player p : Bukkit.getOnlinePlayers()) {
                spawnHologramFor(p, data);
            }
        });
    }

    public void refreshAllData() {
        for (HologramData data : holograms.values()) {
            plugin.getDatabaseManager().fetchTop10Async(data.getKitName(), entries -> {
                cachedTop10.put(data.getKitName().toLowerCase(), entries);
                for (Player p : Bukkit.getOnlinePlayers()) {
                    spawnHologramFor(p, data);
                }
            });
        }
    }

    public void showAllHolograms(Player player) {
        for (HologramData data : holograms.values()) {
            spawnHologramFor(player, data);
        }
    }

    public void hideAllHolograms(Player player) {
        for (HologramData data : holograms.values()) {
            int[] oldIds = data.getViewerEntityIds().remove(player.getUniqueId());
            if (oldIds != null) {
                NMSUtil.destroyEntities(player, oldIds);
            }
        }
    }

    private void spawnHologramFor(Player player, HologramData data) {
        int[] oldIds = data.getViewerEntityIds().remove(player.getUniqueId());
        if (oldIds != null) {
            NMSUtil.destroyEntities(player, oldIds);
        }
        if (!player.getWorld().equals(data.getLocation().getWorld())) return;

        List<DatabaseManager.LeaderboardEntry> entries = cachedTop10.getOrDefault(
                data.getKitName().toLowerCase(), Collections.emptyList());
        List<String> lines = new ArrayList<>();
        lines.add(plugin.getConfigManager().getRawMessage("leaderboard.hologram-header")
                .replace("%kit%", data.getKitName()));

        for (int i = 0; i < entries.size(); i++) {
            DatabaseManager.LeaderboardEntry e = entries.get(i);
            lines.add(plugin.getConfigManager().getRawMessage("leaderboard.hologram-line")
                    .replace("%rank%", String.valueOf(i + 1))
                    .replace("%player%", e.getUsername())
                    .replace("%elo%", String.valueOf(e.getElo()))
                    .replace("%tier%", ColorUtil.getTierDisplay(e.getElo())));
        }

        int[] newIds = new int[lines.size()];
        Location lineLoc = data.getLocation().clone().add(0, (lines.size() - 1) * 0.28, 0);
        for (int i = 0; i < lines.size(); i++) {
            newIds[i] = NMSUtil.spawnHologramLine(player, lineLoc, lines.get(i));
            lineLoc.subtract(0, 0.28, 0);
        }
        data.getViewerEntityIds().put(player.getUniqueId(), newIds);
    }

    public void shutdown() {
        if (refreshTask != null) refreshTask.cancel();
        for (Player p : Bukkit.getOnlinePlayers()) {
            hideAllHolograms(p);
        }
        holograms.clear();
    }
}
