package dev.stormduels.models;

import org.bukkit.scheduler.BukkitTask;

import java.util.*;

public class Tournament {

    public enum TournamentState {
        WAITING, ACTIVE, FINISHED
    }

    private final Kit kit;
    private final int maxPlayers;
    private TournamentState state = TournamentState.WAITING;
    private final List<UUID> participants = new ArrayList<>();
    private final List<UUID> roundAdvancers = new ArrayList<>();
    private final List<Match> activeMatches = new ArrayList<>();
    private final List<String> bracketSummary = new ArrayList<>();
    private int currentRound = 0;
    private BukkitTask task;

    public Tournament(Kit kit, int maxPlayers) {
        this.kit = kit;
        this.maxPlayers = maxPlayers;
    }

    public Kit getKit() { return kit; }
    public int getMaxPlayers() { return maxPlayers; }
    public TournamentState getState() { return state; }
    public void setState(TournamentState state) { this.state = state; }
    public List<UUID> getParticipants() { return participants; }
    public List<UUID> getRoundAdvancers() { return roundAdvancers; }
    public List<Match> getActiveMatches() { return activeMatches; }
    public List<String> getBracketSummary() { return bracketSummary; }
    public int getCurrentRound() { return currentRound; }
    public void setCurrentRound(int currentRound) { this.currentRound = currentRound; }
    public BukkitTask getTask() { return task; }
    public void setTask(BukkitTask task) { this.task = task; }
}
