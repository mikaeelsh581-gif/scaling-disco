package dev.stormduels.models;

import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class Match {

    public enum MatchState {
        STARTING, ACTIVE, ENDING
    }

    public enum MatchType {
        ONE_VS_ONE, TWO_VS_TWO, TOURNAMENT
    }

    public static class PostMatchSnapshot {
        private final String playerName;
        private final double health;
        private final ItemStack[] armor;
        private final ItemStack[] contents;
        private final int potionCount;

        public PostMatchSnapshot(String playerName, double health, ItemStack[] armor, ItemStack[] contents, int potionCount) {
            this.playerName = playerName;
            this.health = health;
            this.armor = armor;
            this.contents = contents;
            this.potionCount = potionCount;
        }

        public String getPlayerName() { return playerName; }
        public double getHealth() { return health; }
        public ItemStack[] getArmor() { return armor; }
        public ItemStack[] getContents() { return contents; }
        public int getPotionCount() { return potionCount; }
    }

    private final UUID matchId = UUID.randomUUID();
    private final Arena arena;
    private final Kit kit;
    private final boolean ranked;
    private final MatchType type;
    private MatchState state = MatchState.STARTING;
    private final List<UUID> team1;
    private final List<UUID> team2;
    private final Set<UUID> alive = ConcurrentHashMap.newKeySet();
    private final Set<UUID> spectators = ConcurrentHashMap.newKeySet();
    private final Map<UUID, Double> damageDealt = new ConcurrentHashMap<>();
    private final Map<UUID, PostMatchSnapshot> snapshots = new ConcurrentHashMap<>();
    private long startTimeMillis;
    private BukkitTask activeTask;
    private BukkitTask hudTask;

    public Match(Arena arena, Kit kit, boolean ranked, MatchType type, List<UUID> team1, List<UUID> team2) {
        this.arena = arena;
        this.kit = kit;
        this.ranked = ranked;
        this.type = type;
        this.team1 = new ArrayList<>(team1);
        this.team2 = new ArrayList<>(team2);
        this.alive.addAll(team1);
        this.alive.addAll(team2);
    }

    public List<UUID> getAllFighters() {
        List<UUID> all = new ArrayList<>(team1.size() + team2.size());
        all.addAll(team1);
        all.addAll(team2);
        return all;
    }

    public List<UUID> getOpponents(UUID player) {
        return team1.contains(player) ? team2 : team1;
    }

    public boolean isSameTeam(UUID a, UUID b) {
        return (team1.contains(a) && team1.contains(b)) || (team2.contains(a) && team2.contains(b));
    }

    public boolean isTeamAlive(List<UUID> team) {
        for (UUID id : team) {
            if (alive.contains(id)) return true;
        }
        return false;
    }

    public void addDamage(UUID attacker, double amount) {
        damageDealt.merge(attacker, amount, Double::sum);
    }

    public double getDamageDealt(UUID uuid) {
        return damageDealt.getOrDefault(uuid, 0.0);
    }

    public UUID getMatchId() { return matchId; }
    public Arena getArena() { return arena; }
    public Kit getKit() { return kit; }
    public boolean isRanked() { return ranked; }
    public MatchType getType() { return type; }
    public MatchState getState() { return state; }
    public void setState(MatchState state) { this.state = state; }
    public List<UUID> getTeam1() { return team1; }
    public List<UUID> getTeam2() { return team2; }
    public Set<UUID> getAlive() { return alive; }
    public Set<UUID> getSpectators() { return spectators; }
    public Map<UUID, PostMatchSnapshot> getSnapshots() { return snapshots; }
    public long getStartTimeMillis() { return startTimeMillis; }
    public void setStartTimeMillis(long startTimeMillis) { this.startTimeMillis = startTimeMillis; }
    public BukkitTask getActiveTask() { return activeTask; }
    public void setActiveTask(BukkitTask activeTask) { this.activeTask = activeTask; }
    public BukkitTask getHudTask() { return hudTask; }
    public void setHudTask(BukkitTask hudTask) { this.hudTask = hudTask; }
}
