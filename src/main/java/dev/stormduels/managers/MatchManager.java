package dev.stormduels.managers;

import dev.stormduels.StormDuels;
import dev.stormduels.models.*;
import dev.stormduels.nms.NMSUtil;
import dev.stormduels.utils.ColorUtil;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.ComponentBuilder;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class MatchManager {

    private final StormDuels plugin;
    private final Map<UUID, Match> activeMatches = new ConcurrentHashMap<>();
    private final Map<UUID, Match> playerMatchMap = new ConcurrentHashMap<>();
    private final Map<UUID, Match> finishedMatches = new ConcurrentHashMap<>();
    private final Map<UUID, DuelRequest> duelRequests = new ConcurrentHashMap<>();

    public MatchManager(StormDuels plugin) {
        this.plugin = plugin;
    }

    public void sendDuelRequest(Player sender, Player target, Kit kit) {
        DuelRequest request = new DuelRequest(sender.getUniqueId(), target.getUniqueId(), kit.getName(),
                plugin.getConfig().getInt("match.duel-request-expire-seconds", 60));
        duelRequests.put(target.getUniqueId(), request);

        sender.sendMessage(plugin.getConfigManager().getMessage("duel.sent")
                .replace("%target%", target.getName())
                .replace("%kit%", kit.getDisplayName()));

        TextComponent base = new TextComponent(plugin.getConfigManager().getMessage("duel.received")
                .replace("%sender%", sender.getName())
                .replace("%kit%", kit.getDisplayName()));

        TextComponent accept = new TextComponent(plugin.getConfigManager().getRawMessage("duel.accept-button"));
        accept.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/duel accept " + sender.getName()));
        accept.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                new ComponentBuilder(plugin.getConfigManager().getRawMessage("duel.accept-hover")
                        .replace("%sender%", sender.getName())).create()));

        TextComponent space = new TextComponent(" ");

        TextComponent deny = new TextComponent(plugin.getConfigManager().getRawMessage("duel.deny-button"));
        deny.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/duel deny " + sender.getName()));
        deny.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                new ComponentBuilder(plugin.getConfigManager().getRawMessage("duel.deny-hover")
                        .replace("%sender%", sender.getName())).create()));

        base.addExtra(accept);
        base.addExtra(space);
        base.addExtra(deny);
        target.spigot().sendMessage(base);
    }

    public DuelRequest getDuelRequest(UUID target) {
        DuelRequest req = duelRequests.get(target);
        if (req != null && req.isExpired()) {
            duelRequests.remove(target);
            return null;
        }
        return req;
    }

    public void removeDuelRequest(UUID target) {
        duelRequests.remove(target);
    }

    public Match startMatch(Arena arena, Kit kit, boolean ranked, Match.MatchType type,
                            List<UUID> team1, List<UUID> team2) {
        arena.setState(Arena.ArenaState.IN_USE);
        Match match = new Match(arena, kit, ranked, type, team1, team2);
        activeMatches.put(match.getMatchId(), match);

        for (UUID id : team1) prepareFighter(id, arena.getSpawn1(), kit, match);
        for (UUID id : team2) prepareFighter(id, arena.getSpawn2(), kit, match);

        for (Player online : Bukkit.getOnlinePlayers()) {
            boolean inThisMatch = match.getAllFighters().contains(online.getUniqueId());
            for (UUID fighterId : match.getAllFighters()) {
                Player fighter = Bukkit.getPlayer(fighterId);
                if (fighter == null || fighter.equals(online)) continue;
                if (inThisMatch) {
                    fighter.showPlayer(online);
                    online.showPlayer(fighter);
                } else {
                    fighter.hidePlayer(online);
                }
            }
        }

        int countdown = plugin.getConfig().getInt("match.countdown-seconds", 5);
        BukkitRunnable startTask = new BukkitRunnable() {
            int remaining = countdown;

            @Override
            public void run() {
                if (match.getState() == Match.MatchState.ENDING) {
                    cancel();
                    return;
                }
                if (remaining > 0) {
                    String title = plugin.getConfigManager().getRawMessage("match.countdown-title")
                            .replace("%seconds%", String.valueOf(remaining));
                    String sub = plugin.getConfigManager().getRawMessage("match.countdown-subtitle");
                    for (UUID id : match.getAllFighters()) {
                        Player p = Bukkit.getPlayer(id);
                        if (p != null) {
                            NMSUtil.sendTitle(p, title, sub, 0, 22, 0);
                            p.playSound(p.getLocation(), Sound.NOTE_PLING, 1.0f, 1.0f);
                        }
                    }
                    remaining--;
                } else {
                    match.setState(Match.MatchState.ACTIVE);
                    match.setStartTimeMillis(System.currentTimeMillis());
                    String title = plugin.getConfigManager().getRawMessage("match.start-title");
                    String sub = plugin.getConfigManager().getRawMessage("match.start-subtitle")
                            .replace("%kit%", kit.getDisplayName());
                    for (UUID id : match.getAllFighters()) {
                        Player p = Bukkit.getPlayer(id);
                        if (p != null) {
                            NMSUtil.sendTitle(p, title, sub, 0, 25, 10);
                            p.playSound(p.getLocation(), Sound.NOTE_PLING, 1.0f, 2.0f);
                        }
                    }
                    startHudTask(match);
                    cancel();
                }
            }
        };
        match.setActiveTask(startTask.runTaskTimer(plugin, 0L, 20L));
        return match;
    }

    private void prepareFighter(UUID uuid, Location loc, Kit kit, Match match) {
        playerMatchMap.put(uuid, match);
        plugin.getQueueManager().leaveQueue(Bukkit.getPlayer(uuid), false);
        Player p = Bukkit.getPlayer(uuid);
        if (p == null) return;
        p.setGameMode(GameMode.SURVIVAL);
        p.setAllowFlight(false);
        p.setFlying(false);
        p.setHealth(20.0);
        p.setFoodLevel(20);
        p.setSaturation(20.0f);
        p.setFireTicks(0);
        p.teleport(loc);
        plugin.getKitManager().applyKit(p, kit);
    }

    private void startHudTask(Match match) {
        String mode = plugin.getConfig().getString("match.hud-mode", "BOSSBAR").toUpperCase();
        BukkitRunnable hud = new BukkitRunnable() {
            @Override
            public void run() {
                if (match.getState() != Match.MatchState.ACTIVE) {
                    cancel();
                    return;
                }
                for (UUID id : match.getAlive()) {
                    Player p = Bukkit.getPlayer(id);
                    if (p == null) continue;
                    List<UUID> opps = match.getOpponents(id);
                    Player opp = null;
                    for (UUID oId : opps) {
                        if (match.getAlive().contains(oId)) {
                            opp = Bukkit.getPlayer(oId);
                            if (opp != null) break;
                        }
                    }
                    if (opp == null) continue;
                    String text = plugin.getConfigManager().getRawMessage("match.hud-format")
                            .replace("%opponent%", opp.getName())
                            .replace("%hp%", String.format("%.1f", opp.getHealth()))
                            .replace("%ping%", String.valueOf(NMSUtil.getPing(opp)));
                    if ("ACTIONBAR".equals(mode)) {
                        NMSUtil.sendActionBar(p, text);
                    } else {
                        NMSUtil.setBossBar(p, text, (float) (opp.getHealth() / opp.getMaxHealth()));
                    }
                }
            }
        };
        match.setHudTask(hud.runTaskTimer(plugin, 0L, 10L));
    }

    public void handleElimination(Match match, Player victim, boolean disconnect) {
        if (match.getState() == Match.MatchState.ENDING) return;
        snapshotPlayer(match, victim);
        match.getAlive().remove(victim.getUniqueId());

        if (!disconnect) {
            victim.setGameMode(GameMode.SPECTATOR);
            victim.setHealth(20.0);
        }

        boolean team1Alive = match.isTeamAlive(match.getTeam1());
        boolean team2Alive = match.isTeamAlive(match.getTeam2());

        if (!team1Alive || !team2Alive) {
            List<UUID> winners = team1Alive ? match.getTeam1() : match.getTeam2();
            List<UUID> losers = team1Alive ? match.getTeam2() : match.getTeam1();
            endMatch(match, winners, losers);
        }
    }

    public void endMatch(Match match, List<UUID> winners, List<UUID> losers) {
        if (match.getState() == Match.MatchState.ENDING) return;
        match.setState(Match.MatchState.ENDING);
        if (match.getActiveTask() != null) match.getActiveTask().cancel();
        if (match.getHudTask() != null) match.getHudTask().cancel();

        for (UUID id : match.getAlive()) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) snapshotPlayer(match, p);
        }

        String winnerName = winners.isEmpty() ? "None" : getPlayerName(winners.get(0));
        for (UUID id : winners) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) {
                NMSUtil.sendTitle(p,
                        plugin.getConfigManager().getRawMessage("match.winner-title"),
                        plugin.getConfigManager().getRawMessage("match.end-subtitle").replace("%winner%", winnerName),
                        0, 60, 10);
                spawnWinHelix(p);
            }
        }
        for (UUID id : losers) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) {
                NMSUtil.sendTitle(p,
                        plugin.getConfigManager().getRawMessage("match.loser-title"),
                        plugin.getConfigManager().getRawMessage("match.end-subtitle").replace("%winner%", winnerName),
                        0, 60, 10);
            }
        }

        if (match.isRanked() && match.getType() == Match.MatchType.ONE_VS_ONE
                && !winners.isEmpty() && !losers.isEmpty()) {
            updateElo(winners.get(0), losers.get(0), match.getKit().getName());
        }

        finishedMatches.put(match.getMatchId(), match);
        sendPostMatchInventories(match);

        if (match.getType() == Match.MatchType.TOURNAMENT && !winners.isEmpty()) {
            plugin.getTournamentManager().onTournamentMatchEnd(match, winners.get(0));
        }

        int delay = plugin.getConfig().getInt("match.end-delay-seconds", 4);
        new BukkitRunnable() {
            @Override
            public void run() {
                cleanupMatch(match);
            }
        }.runTaskLater(plugin, delay * 20L);
    }

    private void cleanupMatch(Match match) {
        activeMatches.remove(match.getMatchId());
        for (UUID id : match.getAllFighters()) {
            playerMatchMap.remove(id);
            Player p = Bukkit.getPlayer(id);
            if (p != null) resetToLobby(p);
        }
        for (UUID specId : new ArrayList<>(match.getSpectators())) {
            Player spec = Bukkit.getPlayer(specId);
            if (spec != null) plugin.getSpectatorManager().stopSpectating(spec, true);
        }
        for (Player a : Bukkit.getOnlinePlayers()) {
            for (Player b : Bukkit.getOnlinePlayers()) {
                if (!a.equals(b) && !plugin.getSpectatorManager().isSpectating(b.getUniqueId())) {
                    a.showPlayer(b);
                }
            }
        }
        plugin.getArenaManager().rollbackArena(match.getArena());
    }

    public void resetToLobby(Player p) {
        NMSUtil.removeBossBar(p);
        p.setMaximumNoDamageTicks(20);
        p.getInventory().clear();
        p.getInventory().setArmorContents(null);
        for (PotionEffect eff : p.getActivePotionEffects()) p.removePotionEffect(eff.getType());
        p.setGameMode(GameMode.SURVIVAL);
        p.setAllowFlight(false);
        p.setFlying(false);
        p.setHealth(20.0);
        p.setFoodLevel(20);
        p.setFireTicks(0);
        p.teleport(plugin.getConfigManager().getSpawnLocation());
        p.updateInventory();
    }

    private void updateElo(UUID winnerId, UUID loserId, String kit) {
        int def = plugin.getConfig().getInt("elo.default-elo", 1000);
        int k = plugin.getConfig().getInt("elo.k-factor", 32);
        PlayerStats wStats = plugin.getDatabaseManager().getCachedStats(winnerId);
        PlayerStats lStats = plugin.getDatabaseManager().getCachedStats(loserId);
        if (wStats == null || lStats == null) return;

        int wOld = wStats.getElo(kit, def);
        int lOld = lStats.getElo(kit, def);
        int wNew = ColorUtil.calculateNewElo(wOld, lOld, true, k);
        int lNew = ColorUtil.calculateNewElo(lOld, wOld, false, k);

        wStats.setElo(kit, wNew);
        wStats.addWin(kit);
        lStats.setElo(kit, lNew);
        lStats.addLoss(kit);

        plugin.getDatabaseManager().savePlayerStatsAsync(wStats);
        plugin.getDatabaseManager().savePlayerStatsAsync(lStats);

        Player wp = Bukkit.getPlayer(winnerId);
        if (wp != null) {
            wp.sendMessage(plugin.getConfigManager().getMessage("match.elo-change")
                    .replace("%kit%", kit).replace("%old%", String.valueOf(wOld))
                    .replace("%new%", String.valueOf(wNew)).replace("%delta%", "&a+" + (wNew - wOld))
                    .replace("%tier%", ColorUtil.getTierDisplay(wNew)));
        }
        Player lp = Bukkit.getPlayer(loserId);
        if (lp != null) {
            lp.sendMessage(plugin.getConfigManager().getMessage("match.elo-change")
                    .replace("%kit%", kit).replace("%old%", String.valueOf(lOld))
                    .replace("%new%", String.valueOf(lNew)).replace("%delta%", "&c" + (lNew - lOld))
                    .replace("%tier%", ColorUtil.getTierDisplay(lNew)));
        }
    }

    private void snapshotPlayer(Match match, Player p) {
        if (match.getSnapshots().containsKey(p.getUniqueId())) return;
        int pots = 0;
        for (ItemStack item : p.getInventory().getContents()) {
            if (item != null && item.getType() == Material.POTION && item.getDurability() == 16421) {
                pots += item.getAmount();
            }
        }
        match.getSnapshots().put(p.getUniqueId(), new Match.PostMatchSnapshot(
                p.getName(), p.getHealth(),
                p.getInventory().getArmorContents().clone(),
                p.getInventory().getContents().clone(),
                pots
        ));
    }

    private void sendPostMatchInventories(Match match) {
        String header = plugin.getConfigManager().getRawMessage("match.post-match-header");
        TextComponent line = new TextComponent(plugin.getConfigManager().getMessage("match.post-match-inventories"));
        for (UUID id : match.getAllFighters()) {
            Match.PostMatchSnapshot snap = match.getSnapshots().get(id);
            if (snap == null) continue;
            TextComponent btn = new TextComponent(plugin.getConfigManager().getRawMessage("match.post-match-button")
                    .replace("%player%", snap.getPlayerName()));
            btn.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND,
                    "/matchinv " + match.getMatchId() + " " + id));
            btn.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                    new ComponentBuilder(plugin.getConfigManager().getRawMessage("match.post-match-hover")
                            .replace("%player%", snap.getPlayerName())).create()));
            line.addExtra(btn);
            line.addExtra(new TextComponent(" "));
        }
        for (UUID id : match.getAllFighters()) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) {
                p.sendMessage(header);
                p.spigot().sendMessage(line);
                p.sendMessage(header);
            }
        }
    }

    private void spawnWinHelix(Player winner) {
        new BukkitRunnable() {
            double y = 0;
            double angle = 0;

            @Override
            public void run() {
                if (!winner.isOnline() || y > 2.5) {
                    cancel();
                    return;
                }
                double x = Math.cos(angle) * 0.9;
                double z = Math.sin(angle) * 0.9;
                Location loc = winner.getLocation().clone().add(x, y, z);
                for (Player viewer : winner.getWorld().getPlayers()) {
                    NMSUtil.sendParticle(viewer, "FLAME", loc, 0f, 0f, 0f, 0f, 1);
                }
                y += 0.15;
                angle += 0.5;
            }
        }.runTaskTimer(plugin, 0L, 2L);
    }

    private String getPlayerName(UUID uuid) {
        Player p = Bukkit.getPlayer(uuid);
        return p != null ? p.getName() : Bukkit.getOfflinePlayer(uuid).getName();
    }

    public Match getMatch(UUID playerUuid) { return playerMatchMap.get(playerUuid); }
    public Match getMatchById(UUID matchId) { return activeMatches.getOrDefault(matchId, finishedMatches.get(matchId)); }
    public boolean isInMatch(UUID uuid) { return playerMatchMap.containsKey(uuid); }
    public Collection<Match> getActiveMatches() { return activeMatches.values(); }

    public int getInFightCount(String kitName, boolean ranked, boolean twoVsTwo) {
        int count = 0;
        for (Match m : activeMatches.values()) {
            if (m.getKit().getName().equalsIgnoreCase(kitName)
                    && m.isRanked() == ranked
                    && (m.getType() == Match.MatchType.TWO_VS_TWO) == twoVsTwo) {
                count += m.getAllFighters().size();
            }
        }
        return count;
    }

    public void forceEndAllMatches() {
        for (Match match : new ArrayList<>(activeMatches.values())) {
            cleanupMatch(match);
        }
    }
}
