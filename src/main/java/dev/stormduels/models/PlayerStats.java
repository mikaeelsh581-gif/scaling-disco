package dev.stormduels.models;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PlayerStats {

    private final UUID uuid;
    private String username;
    private final Map<String, Integer> kitElo = new ConcurrentHashMap<>();
    private final Map<String, Integer> kitWins = new ConcurrentHashMap<>();
    private final Map<String, Integer> kitLosses = new ConcurrentHashMap<>();
    private int winStreak;
    private int bestStreak;
    private final Map<String, String> kitLayouts = new ConcurrentHashMap<>();

    public PlayerStats(UUID uuid, String username) {
        this.uuid = uuid;
        this.username = username;
    }

    public int getElo(String kit, int defaultElo) {
        return kitElo.getOrDefault(kit.toLowerCase(), defaultElo);
    }

    public void setElo(String kit, int elo) {
        kitElo.put(kit.toLowerCase(), Math.max(0, elo));
    }

    public int getGlobalElo(int defaultElo) {
        if (kitElo.isEmpty()) return defaultElo;
        int sum = 0;
        for (int v : kitElo.values()) sum += v;
        return sum / kitElo.size();
    }

    public int getWins(String kit) {
        return kitWins.getOrDefault(kit.toLowerCase(), 0);
    }

    public void addWin(String kit) {
        kitWins.merge(kit.toLowerCase(), 1, Integer::sum);
        winStreak++;
        if (winStreak > bestStreak) bestStreak = winStreak;
    }

    public void setWins(String kit, int wins) {
        kitWins.put(kit.toLowerCase(), wins);
    }

    public int getLosses(String kit) {
        return kitLosses.getOrDefault(kit.toLowerCase(), 0);
    }

    public void addLoss(String kit) {
        kitLosses.merge(kit.toLowerCase(), 1, Integer::sum);
        winStreak = 0;
    }

    public void setLosses(String kit, int losses) {
        kitLosses.put(kit.toLowerCase(), losses);
    }

    public String getLayout(String kit) {
        return kitLayouts.get(kit.toLowerCase());
    }

    public void setLayout(String kit, String base64) {
        if (base64 == null) {
            kitLayouts.remove(kit.toLowerCase());
        } else {
            kitLayouts.put(kit.toLowerCase(), base64);
        }
    }

    public UUID getUuid() { return uuid; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public int getWinStreak() { return winStreak; }
    public void setWinStreak(int winStreak) { this.winStreak = winStreak; }
    public int getBestStreak() { return bestStreak; }
    public void setBestStreak(int bestStreak) { this.bestStreak = bestStreak; }
    public Map<String, Integer> getKitEloMap() { return kitElo; }
    public Map<String, Integer> getKitWinsMap() { return kitWins; }
    public Map<String, Integer> getKitLossesMap() { return kitLosses; }
    public Map<String, String> getKitLayoutsMap() { return kitLayouts; }
}
