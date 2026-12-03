package dev.stormduels.database;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import dev.stormduels.StormDuels;
import dev.stormduels.models.PlayerStats;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.File;
import java.sql.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public class DatabaseManager {

    public static class LeaderboardEntry {
        private final String username;
        private final int elo;

        public LeaderboardEntry(String username, int elo) {
            this.username = username;
            this.elo = elo;
        }

        public String getUsername() { return username; }
        public int getElo() { return elo; }
    }

    private final StormDuels plugin;
    private HikariDataSource dataSource;
    private final Map<UUID, PlayerStats> statsCache = new ConcurrentHashMap<>();

    public DatabaseManager(StormDuels plugin) {
        this.plugin = plugin;
    }

    public void init() {
        FileConfiguration cfg = plugin.getConfig();
        String type = cfg.getString("database.type", "SQLITE").toUpperCase();
        HikariConfig hikari = new HikariConfig();

        if ("MYSQL".equals(type)) {
            String host = cfg.getString("database.mysql.host", "localhost");
            int port = cfg.getInt("database.mysql.port", 3306);
            String db = cfg.getString("database.mysql.database", "stormduels");
            hikari.setJdbcUrl("jdbc:mysql://" + host + ":" + port + "/" + db + "?useSSL=false&autoReconnect=true");
            hikari.setUsername(cfg.getString("database.mysql.username", "root"));
            hikari.setPassword(cfg.getString("database.mysql.password", ""));
            hikari.setMaximumPoolSize(cfg.getInt("database.mysql.pool-size", 10));
        } else {
            File dbFile = new File(plugin.getDataFolder(), cfg.getString("database.sqlite-file", "stormduels.db"));
            hikari.setJdbcUrl("jdbc:sqlite:" + dbFile.getAbsolutePath());
            hikari.setDriverClassName("org.sqlite.JDBC");
            hikari.setMaximumPoolSize(1);
        }

        this.dataSource = new HikariDataSource(hikari);
        createTables();
    }

    private void createTables() {
        try (Connection conn = dataSource.getConnection(); Statement st = conn.createStatement()) {
            st.executeUpdate("CREATE TABLE IF NOT EXISTS storm_players (" +
                    "uuid VARCHAR(36) PRIMARY KEY," +
                    "username VARCHAR(16) NOT NULL," +
                    "win_streak INT DEFAULT 0," +
                    "best_streak INT DEFAULT 0)");
            st.executeUpdate("CREATE TABLE IF NOT EXISTS storm_kit_stats (" +
                    "uuid VARCHAR(36) NOT NULL," +
                    "kit VARCHAR(32) NOT NULL," +
                    "elo INT DEFAULT 1000," +
                    "wins INT DEFAULT 0," +
                    "losses INT DEFAULT 0," +
                    "PRIMARY KEY (uuid, kit))");
            st.executeUpdate("CREATE TABLE IF NOT EXISTS storm_kit_layouts (" +
                    "uuid VARCHAR(36) NOT NULL," +
                    "kit VARCHAR(32) NOT NULL," +
                    "layout TEXT NOT NULL," +
                    "PRIMARY KEY (uuid, kit))");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public PlayerStats getCachedStats(UUID uuid) {
        return statsCache.get(uuid);
    }

    public void removeCachedStats(UUID uuid) {
        statsCache.remove(uuid);
    }

    public void loadPlayerStatsAsync(UUID uuid, String username, Consumer<PlayerStats> callback) {
        new BukkitRunnable() {
            @Override
            public void run() {
                PlayerStats stats = loadPlayerStatsSync(uuid, username);
                statsCache.put(uuid, stats);
                if (callback != null) {
                    new BukkitRunnable() {
                        @Override
                        public void run() {
                            callback.accept(stats);
                        }
                    }.runTask(plugin);
                }
            }
        }.runTaskAsynchronously(plugin);
    }

    private PlayerStats loadPlayerStatsSync(UUID uuid, String username) {
        PlayerStats stats = new PlayerStats(uuid, username);
        try (Connection conn = dataSource.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement("SELECT win_streak, best_streak FROM storm_players WHERE uuid = ?")) {
                ps.setString(1, uuid.toString());
                ResultSet rs = ps.executeQuery();
                if (rs.next()) {
                    stats.setWinStreak(rs.getInt("win_streak"));
                    stats.setBestStreak(rs.getInt("best_streak"));
                }
            }
            try (PreparedStatement ps = conn.prepareStatement("SELECT kit, elo, wins, losses FROM storm_kit_stats WHERE uuid = ?")) {
                ps.setString(1, uuid.toString());
                ResultSet rs = ps.executeQuery();
                while (rs.next()) {
                    String kit = rs.getString("kit");
                    stats.setElo(kit, rs.getInt("elo"));
                    stats.setWins(kit, rs.getInt("wins"));
                    stats.setLosses(kit, rs.getInt("losses"));
                }
            }
            try (PreparedStatement ps = conn.prepareStatement("SELECT kit, layout FROM storm_kit_layouts WHERE uuid = ?")) {
                ps.setString(1, uuid.toString());
                ResultSet rs = ps.executeQuery();
                while (rs.next()) {
                    stats.setLayout(rs.getString("kit"), rs.getString("layout"));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return stats;
    }

    public void savePlayerStatsAsync(PlayerStats stats) {
        if (stats == null) return;
        new BukkitRunnable() {
            @Override
            public void run() {
                savePlayerStatsSync(stats);
            }
        }.runTaskAsynchronously(plugin);
    }

    private void savePlayerStatsSync(PlayerStats stats) {
        try (Connection conn = dataSource.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "REPLACE INTO storm_players (uuid, username, win_streak, best_streak) VALUES (?, ?, ?, ?)")) {
                ps.setString(1, stats.getUuid().toString());
                ps.setString(2, stats.getUsername());
                ps.setInt(3, stats.getWinStreak());
                ps.setInt(4, stats.getBestStreak());
                ps.executeUpdate();
            }
            for (String kit : stats.getKitEloMap().keySet()) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "REPLACE INTO storm_kit_stats (uuid, kit, elo, wins, losses) VALUES (?, ?, ?, ?, ?)")) {
                    ps.setString(1, stats.getUuid().toString());
                    ps.setString(2, kit);
                    ps.setInt(3, stats.getElo(kit, plugin.getConfig().getInt("elo.default-elo", 1000)));
                    ps.setInt(4, stats.getWins(kit));
                    ps.setInt(5, stats.getLosses(kit));
                    ps.executeUpdate();
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void saveKitLayoutAsync(UUID uuid, String kit, String base64) {
        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection conn = dataSource.getConnection()) {
                    if (base64 == null) {
                        try (PreparedStatement ps = conn.prepareStatement(
                                "DELETE FROM storm_kit_layouts WHERE uuid = ? AND kit = ?")) {
                            ps.setString(1, uuid.toString());
                            ps.setString(2, kit.toLowerCase());
                            ps.executeUpdate();
                        }
                    } else {
                        try (PreparedStatement ps = conn.prepareStatement(
                                "REPLACE INTO storm_kit_layouts (uuid, kit, layout) VALUES (?, ?, ?)")) {
                            ps.setString(1, uuid.toString());
                            ps.setString(2, kit.toLowerCase());
                            ps.setString(3, base64);
                            ps.executeUpdate();
                        }
                    }
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
        }.runTaskAsynchronously(plugin);
    }

    public void fetchTop10Async(String kit, Consumer<List<LeaderboardEntry>> callback) {
        new BukkitRunnable() {
            @Override
            public void run() {
                List<LeaderboardEntry> results = new ArrayList<>();
                String sql = "SELECT p.username, s.elo FROM storm_kit_stats s " +
                        "JOIN storm_players p ON s.uuid = p.uuid " +
                        "WHERE s.kit = ? ORDER BY s.elo DESC LIMIT 10";
                try (Connection conn = dataSource.getConnection();
                     PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, kit.toLowerCase());
                    ResultSet rs = ps.executeQuery();
                    while (rs.next()) {
                        results.add(new LeaderboardEntry(rs.getString("username"), rs.getInt("elo")));
                    }
                } catch (SQLException e) {
                    e.printStackTrace();
                }
                new BukkitRunnable() {
                    @Override
                    public void run() {
                        callback.accept(results);
                    }
                }.runTask(plugin);
            }
        }.runTaskAsynchronously(plugin);
    }

    public void shutdown() {
        for (PlayerStats stats : statsCache.values()) {
            savePlayerStatsSync(stats);
        }
        statsCache.clear();
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }
    }
}
