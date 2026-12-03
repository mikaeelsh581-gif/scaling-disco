package dev.stormduels.utils;

import dev.stormduels.StormDuels;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;

public class ConfigManager {

    private final StormDuels plugin;
    private FileConfiguration messagesConfig;
    private FileConfiguration kitsConfig;
    private FileConfiguration arenasConfig;
    private FileConfiguration leaderboardsConfig;

    private File messagesFile;
    private File kitsFile;
    private File arenasFile;
    private File leaderboardsFile;

    public ConfigManager(StormDuels plugin) {
        this.plugin = plugin;
    }

    public void loadAll() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();

        messagesFile = ensureResource("messages.yml");
        kitsFile = ensureResource("kits.yml");
        arenasFile = ensureEmpty("arenas.yml");
        leaderboardsFile = ensureEmpty("leaderboards.yml");

        messagesConfig = YamlConfiguration.loadConfiguration(messagesFile);
        kitsConfig = YamlConfiguration.loadConfiguration(kitsFile);
        arenasConfig = YamlConfiguration.loadConfiguration(arenasFile);
        leaderboardsConfig = YamlConfiguration.loadConfiguration(leaderboardsFile);
    }

    private File ensureResource(String name) {
        File file = new File(plugin.getDataFolder(), name);
        if (!file.exists()) {
            plugin.saveResource(name, false);
        }
        return file;
    }

    private File ensureEmpty(String name) {
        File file = new File(plugin.getDataFolder(), name);
        if (!file.exists()) {
            try {
                if (!plugin.getDataFolder().exists()) plugin.getDataFolder().mkdirs();
                file.createNewFile();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        return file;
    }

    public String getMessage(String path) {
        String prefix = messagesConfig.getString("prefix", "");
        String msg = messagesConfig.getString(path, "&cMissing message: " + path);
        return ColorUtil.color(prefix + msg);
    }

    public String getRawMessage(String path) {
        return ColorUtil.color(messagesConfig.getString(path, path));
    }

    public Location getSpawnLocation() {
        FileConfiguration cfg = plugin.getConfig();
        World world = Bukkit.getWorld(cfg.getString("spawn.world", "world"));
        if (world == null) world = Bukkit.getWorlds().get(0);
        return new Location(
                world,
                cfg.getDouble("spawn.x", 0.5),
                cfg.getDouble("spawn.y", 65.0),
                cfg.getDouble("spawn.z", 0.5),
                (float) cfg.getDouble("spawn.yaw", 0.0),
                (float) cfg.getDouble("spawn.pitch", 0.0)
        );
    }

    public void saveArenas() {
        try { arenasConfig.save(arenasFile); } catch (IOException e) { e.printStackTrace(); }
    }

    public void saveLeaderboards() {
        try { leaderboardsConfig.save(leaderboardsFile); } catch (IOException e) { e.printStackTrace(); }
    }

    public FileConfiguration getMessagesConfig() { return messagesConfig; }
    public FileConfiguration getKitsConfig() { return kitsConfig; }
    public FileConfiguration getArenasConfig() { return arenasConfig; }
    public FileConfiguration getLeaderboardsConfig() { return leaderboardsConfig; }
}
