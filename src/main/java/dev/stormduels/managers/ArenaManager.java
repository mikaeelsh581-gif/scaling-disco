package dev.stormduels.managers;

import dev.stormduels.StormDuels;
import dev.stormduels.models.Arena;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.*;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ArenaManager {

    private final StormDuels plugin;
    private final Map<String, Arena> arenas = new ConcurrentHashMap<>();

    public ArenaManager(StormDuels plugin) {
        this.plugin = plugin;
    }

    public void loadArenas() {
        arenas.clear();
        FileConfiguration cfg = plugin.getConfigManager().getArenasConfig();
        ConfigurationSection sec = cfg.getConfigurationSection("arenas");
        if (sec == null) return;

        for (String name : sec.getKeys(false)) {
            Arena arena = new Arena(name);
            String path = "arenas." + name + ".";
            arena.setPos1(readLocation(cfg, path + "pos1"));
            arena.setPos2(readLocation(cfg, path + "pos2"));
            arena.setSpawn1(readLocation(cfg, path + "spawn1"));
            arena.setSpawn2(readLocation(cfg, path + "spawn2"));
            arena.setSpectatorSpawn(readLocation(cfg, path + "spectatorSpawn"));
            arena.setKitType(cfg.getString(path + "kitType", "any"));
            arena.setEnabled(cfg.getBoolean(path + "enabled", false));
            arenas.put(name.toLowerCase(), arena);
        }
    }

    public void saveArena(Arena arena) {
        arenas.put(arena.getName().toLowerCase(), arena);
        FileConfiguration cfg = plugin.getConfigManager().getArenasConfig();
        String path = "arenas." + arena.getName() + ".";
        writeLocation(cfg, path + "pos1", arena.getPos1());
        writeLocation(cfg, path + "pos2", arena.getPos2());
        writeLocation(cfg, path + "spawn1", arena.getSpawn1());
        writeLocation(cfg, path + "spawn2", arena.getSpawn2());
        writeLocation(cfg, path + "spectatorSpawn", arena.getSpectatorSpawn());
        cfg.set(path + "kitType", arena.getKitType());
        cfg.set(path + "enabled", arena.isEnabled());
        plugin.getConfigManager().saveArenas();
    }

    public Arena getArena(String name) {
        return arenas.get(name.toLowerCase());
    }

    public Arena findAvailableArena(String kitName) {
        List<Arena> candidates = new ArrayList<>();
        for (Arena arena : arenas.values()) {
            if (!arena.isEnabled() || !arena.isSetupComplete()) continue;
            if (arena.getState() != Arena.ArenaState.READY) continue;
            if ("any".equalsIgnoreCase(arena.getKitType()) || arena.getKitType().equalsIgnoreCase(kitName)) {
                candidates.add(arena);
            }
        }
        if (candidates.isEmpty()) return null;
        return candidates.get(new Random().nextInt(candidates.size()));
    }

    public Arena getArenaAt(Location loc) {
        for (Arena arena : arenas.values()) {
            if (arena.isInside(loc)) return arena;
        }
        return null;
    }

    @SuppressWarnings("deprecation")
    public void rollbackArena(Arena arena) {
        arena.setState(Arena.ArenaState.RESETTING);

        if (arena.getPos1() != null && arena.getPos1().getWorld() != null) {
            for (Entity entity : arena.getPos1().getWorld().getEntities()) {
                if ((entity instanceof Item || entity instanceof Arrow || entity instanceof EnderPearl
                        || entity instanceof ExperienceOrb || entity instanceof ThrownPotion)
                        && arena.isInside(entity.getLocation())) {
                    entity.remove();
                }
            }
        }

        List<Arena.BlockSnapshot> snapshots = new ArrayList<>(arena.getModifiedBlocks().values());
        arena.getModifiedBlocks().clear();

        if (snapshots.isEmpty()) {
            arena.setState(Arena.ArenaState.READY);
            return;
        }

        int batchSize = plugin.getConfig().getInt("match.rollback-blocks-per-tick", 250);
        new BukkitRunnable() {
            int index = 0;

            @Override
            public void run() {
                int processed = 0;
                while (index < snapshots.size() && processed < batchSize) {
                    Arena.BlockSnapshot snap = snapshots.get(index++);
                    Block block = snap.getLocation().getBlock();
                    block.setType(snap.getMaterial(), false);
                    block.setData(snap.getData(), false);
                    processed++;
                }
                if (index >= snapshots.size()) {
                    arena.setState(Arena.ArenaState.READY);
                    cancel();
                }
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    private Location readLocation(FileConfiguration cfg, String path) {
        if (!cfg.contains(path + ".world")) return null;
        World world = Bukkit.getWorld(cfg.getString(path + ".world"));
        if (world == null) return null;
        return new Location(
                world,
                cfg.getDouble(path + ".x"),
                cfg.getDouble(path + ".y"),
                cfg.getDouble(path + ".z"),
                (float) cfg.getDouble(path + ".yaw", 0.0),
                (float) cfg.getDouble(path + ".pitch", 0.0)
        );
    }

    private void writeLocation(FileConfiguration cfg, String path, Location loc) {
        if (loc == null || loc.getWorld() == null) return;
        cfg.set(path + ".world", loc.getWorld().getName());
        cfg.set(path + ".x", loc.getX());
        cfg.set(path + ".y", loc.getY());
        cfg.set(path + ".z", loc.getZ());
        cfg.set(path + ".yaw", loc.getYaw());
        cfg.set(path + ".pitch", loc.getPitch());
    }

    public Collection<Arena> getAllArenas() {
        return arenas.values();
    }
}
