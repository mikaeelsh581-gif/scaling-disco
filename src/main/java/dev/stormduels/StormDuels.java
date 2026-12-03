package dev.stormduels;

import dev.stormduels.commands.*;
import dev.stormduels.database.DatabaseManager;
import dev.stormduels.listeners.*;
import dev.stormduels.managers.*;
import dev.stormduels.nms.NMSUtil;
import dev.stormduels.utils.ConfigManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public class StormDuels extends JavaPlugin {

    private static StormDuels instance;
    private ConfigManager configManager;
    private DatabaseManager databaseManager;
    private ArenaManager arenaManager;
    private KitManager kitManager;
    private QueueManager queueManager;
    private MatchManager matchManager;
    private SpectatorManager spectatorManager;
    private TournamentManager tournamentManager;
    private LeaderboardManager leaderboardManager;

    @Override
    public void onEnable() {
        instance = this;
        NMSUtil.init();

        this.configManager = new ConfigManager(this);
        this.configManager.loadAll();

        this.databaseManager = new DatabaseManager(this);
        this.databaseManager.init();

        this.kitManager = new KitManager(this);
        this.kitManager.loadKits();

        this.arenaManager = new ArenaManager(this);
        this.arenaManager.loadArenas();

        this.matchManager = new MatchManager(this);
        this.queueManager = new QueueManager(this);
        this.spectatorManager = new SpectatorManager(this);
        this.tournamentManager = new TournamentManager(this);
        this.leaderboardManager = new LeaderboardManager(this);
        this.leaderboardManager.loadHolograms();

        registerCommands();
        registerListeners();

        for (Player player : Bukkit.getOnlinePlayers()) {
            databaseManager.loadPlayerStatsAsync(player.getUniqueId(), player.getName(), stats -> {
                if (player.isOnline()) {
                    leaderboardManager.showAllHolograms(player);
                }
            });
        }

        getLogger().info("StormDuels enabled successfully for 1.8.8/1.8.9.");
    }

    @Override
    public void onDisable() {
        if (tournamentManager != null) {
            tournamentManager.shutdown();
        }
        if (matchManager != null) {
            matchManager.forceEndAllMatches();
        }
        if (queueManager != null) {
            queueManager.clearAll();
        }
        if (leaderboardManager != null) {
            leaderboardManager.shutdown();
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            NMSUtil.removeBossBar(player);
        }
        if (databaseManager != null) {
            databaseManager.shutdown();
        }
        getLogger().info("StormDuels disabled cleanly.");
    }

    private void registerCommands() {
        getCommand("duel").setExecutor(new DuelCommand(this));
        getCommand("queue").setExecutor(new QueueCommand(this));
        getCommand("kiteditor").setExecutor(new KitEditorCommand(this));
        getCommand("spectate").setExecutor(new SpectateCommand(this));
        getCommand("leaderboard").setExecutor(new LeaderboardCommand(this));
        getCommand("tournament").setExecutor(new TournamentCommand(this));
        getCommand("duels").setExecutor(new DuelsAdminCommand(this));
        getCommand("matchinv").setExecutor(new MatchInventoryCommand(this));
    }

    private void registerListeners() {
        Bukkit.getPluginManager().registerEvents(new PlayerConnectionListener(this), this);
        Bukkit.getPluginManager().registerEvents(new MatchListener(this), this);
        Bukkit.getPluginManager().registerEvents(new ArenaRollbackListener(this), this);
        Bukkit.getPluginManager().registerEvents(new GUIListener(this), this);
    }

    public static StormDuels getInstance() { return instance; }
    public ConfigManager getConfigManager() { return configManager; }
    public DatabaseManager getDatabaseManager() { return databaseManager; }
    public ArenaManager getArenaManager() { return arenaManager; }
    public KitManager getKitManager() { return kitManager; }
    public QueueManager getQueueManager() { return queueManager; }
    public MatchManager getMatchManager() { return matchManager; }
    public SpectatorManager getSpectatorManager() { return spectatorManager; }
    public TournamentManager getTournamentManager() { return tournamentManager; }
    public LeaderboardManager getLeaderboardManager() { return leaderboardManager; }
}
