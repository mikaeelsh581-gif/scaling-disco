package dev.stormduels.managers;

import dev.stormduels.StormDuels;
import dev.stormduels.models.*;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.ComponentBuilder;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;

public class TournamentManager {

    private final StormDuels plugin;
    private Tournament currentTournament;

    public TournamentManager(StormDuels plugin) {
        this.plugin = plugin;
    }

    public void startTournament(Kit kit, int maxPlayers) {
        if (currentTournament != null && currentTournament.getState() != Tournament.TournamentState.FINISHED) {
            return;
        }
        currentTournament = new Tournament(kit, maxPlayers);
        int countdown = plugin.getConfig().getInt("tournament.join-countdown-seconds", 60);

        TextComponent msg = new TextComponent(plugin.getConfigManager().getRawMessage("tournament.started")
                .replace("%kit%", kit.getDisplayName())
                .replace("%max%", String.valueOf(maxPlayers))
                .replace("%seconds%", String.valueOf(countdown)));
        TextComponent joinBtn = new TextComponent(plugin.getConfigManager().getRawMessage("tournament.join-button"));
        joinBtn.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/tournament join"));
        joinBtn.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                new ComponentBuilder(plugin.getConfigManager().getRawMessage("tournament.join-hover")
                        .replace("%kit%", kit.getName())).create()));
        msg.addExtra(joinBtn);

        for (Player p : Bukkit.getOnlinePlayers()) {
            p.spigot().sendMessage(msg);
        }

        currentTournament.setTask(new BukkitRunnable() {
            @Override
            public void run() {
                if (currentTournament == null || currentTournament.getState() != Tournament.TournamentState.WAITING) {
                    return;
                }
                if (currentTournament.getParticipants().size() < 2) {
                    Bukkit.broadcastMessage(plugin.getConfigManager().getMessage("tournament.cancelled"));
                    currentTournament = null;
                    return;
                }
                currentTournament.setState(Tournament.TournamentState.ACTIVE);
                startNextRound();
            }
        }.runTaskLater(plugin, countdown * 20L));
    }

    public void joinTournament(Player player) {
        if (currentTournament == null || currentTournament.getState() != Tournament.TournamentState.WAITING) {
            player.sendMessage(plugin.getConfigManager().getMessage("tournament.not-running"));
            return;
        }
        if (currentTournament.getParticipants().contains(player.getUniqueId())) return;
        if (currentTournament.getParticipants().size() >= currentTournament.getMaxPlayers()) {
            player.sendMessage(plugin.getConfigManager().getMessage("tournament.full"));
            return;
        }
        currentTournament.getParticipants().add(player.getUniqueId());
        player.sendMessage(plugin.getConfigManager().getMessage("tournament.joined")
                .replace("%current%", String.valueOf(currentTournament.getParticipants().size()))
                .replace("%max%", String.valueOf(currentTournament.getMaxPlayers())));
    }

    public void leaveTournament(Player player) {
        if (currentTournament == null) return;
        if (currentTournament.getParticipants().remove(player.getUniqueId())) {
            player.sendMessage(plugin.getConfigManager().getMessage("tournament.left"));
        }
    }

    private void startNextRound() {
        if (currentTournament == null) return;
        List<UUID> pool = new ArrayList<>(currentTournament.getParticipants());
        if (pool.size() == 1) {
            String winnerName = Bukkit.getOfflinePlayer(pool.get(0)).getName();
            Bukkit.broadcastMessage(plugin.getConfigManager().getRawMessage("tournament.champion")
                    .replace("%winner%", winnerName)
                    .replace("%kit%", currentTournament.getKit().getDisplayName()));
            currentTournament.setState(Tournament.TournamentState.FINISHED);
            currentTournament = null;
            return;
        }

        currentTournament.setCurrentRound(currentTournament.getCurrentRound() + 1);
        currentTournament.getRoundAdvancers().clear();
        currentTournament.getActiveMatches().clear();
        currentTournament.getBracketSummary().clear();

        Collections.shuffle(pool);
        int n = pool.size();
        int nextPow2 = Integer.highestOneBit(n - 1) << 1;
        int numByes = nextPow2 - n;

        int index = 0;
        for (int i = 0; i < numByes; i++) {
            UUID byePlayer = pool.get(index++);
            currentTournament.getRoundAdvancers().add(byePlayer);
            String name = Bukkit.getOfflinePlayer(byePlayer).getName();
            currentTournament.getBracketSummary().add("&e" + name + " &7(BYE)");
            Bukkit.broadcastMessage(plugin.getConfigManager().getRawMessage("tournament.bye-advance")
                    .replace("%player%", name));
        }

        while (index + 1 < pool.size()) {
            UUID p1 = pool.get(index++);
            UUID p2 = pool.get(index++);
            Arena arena = plugin.getArenaManager().findAvailableArena(currentTournament.getKit().getName());
            if (arena == null) {
                currentTournament.getRoundAdvancers().add(p1);
                continue;
            }
            Match match = plugin.getMatchManager().startMatch(
                    arena, currentTournament.getKit(), false, Match.MatchType.TOURNAMENT,
                    Collections.singletonList(p1), Collections.singletonList(p2)
            );
            currentTournament.getActiveMatches().add(match);
            currentTournament.getBracketSummary().add("&b" + Bukkit.getOfflinePlayer(p1).getName()
                    + " &7vs &b" + Bukkit.getOfflinePlayer(p2).getName());
        }

        Bukkit.broadcastMessage(plugin.getConfigManager().getRawMessage("tournament.round-start")
                .replace("%round%", String.valueOf(currentTournament.getCurrentRound()))
                .replace("%matches%", String.valueOf(currentTournament.getActiveMatches().size())));

        if (currentTournament.getActiveMatches().isEmpty()) {
            currentTournament.getParticipants().clear();
            currentTournament.getParticipants().addAll(currentTournament.getRoundAdvancers());
            startNextRound();
            return;
        }

        int timeLimit = plugin.getConfig().getInt("tournament.match-time-limit-seconds", 300);
        currentTournament.setTask(new BukkitRunnable() {
            @Override
            public void run() {
                if (currentTournament == null) return;
                for (Match m : new ArrayList<>(currentTournament.getActiveMatches())) {
                    if (m.getState() != Match.MatchState.ENDING) {
                        UUID p1 = m.getTeam1().get(0);
                        UUID p2 = m.getTeam2().get(0);
                        UUID winner = m.getDamageDealt(p1) >= m.getDamageDealt(p2) ? p1 : p2;
                        UUID loser = winner.equals(p1) ? p2 : p1;
                        Bukkit.broadcastMessage(plugin.getConfigManager().getMessage("tournament.time-limit"));
                        plugin.getMatchManager().endMatch(m, Collections.singletonList(winner), Collections.singletonList(loser));
                    }
                }
            }
        }.runTaskLater(plugin, timeLimit * 20L));
    }

    public void onTournamentMatchEnd(Match match, UUID winner) {
        if (currentTournament == null) return;
        currentTournament.getActiveMatches().remove(match);
        currentTournament.getRoundAdvancers().add(winner);

        if (currentTournament.getActiveMatches().isEmpty()) {
            if (currentTournament.getTask() != null) currentTournament.getTask().cancel();
            currentTournament.getParticipants().clear();
            currentTournament.getParticipants().addAll(currentTournament.getRoundAdvancers());
            int delay = plugin.getConfig().getInt("tournament.round-delay-seconds", 5);
            new BukkitRunnable() {
                @Override
                public void run() {
                    startNextRound();
                }
            }.runTaskLater(plugin, delay * 20L);
        }
    }

    public void cancelTournament() {
        if (currentTournament == null) return;
        if (currentTournament.getTask() != null) currentTournament.getTask().cancel();
        currentTournament.setState(Tournament.TournamentState.FINISHED);
        currentTournament = null;
        Bukkit.broadcastMessage(plugin.getConfigManager().getMessage("tournament.cancelled"));
    }

    public void shutdown() {
        if (currentTournament != null && currentTournament.getTask() != null) {
            currentTournament.getTask().cancel();
        }
        currentTournament = null;
    }

    public Tournament getCurrentTournament() { return currentTournament; }
}
