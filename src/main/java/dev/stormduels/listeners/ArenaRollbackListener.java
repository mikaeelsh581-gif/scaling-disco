package dev.stormduels.listeners;

import dev.stormduels.StormDuels;
import dev.stormduels.models.Arena;
import dev.stormduels.models.Match;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;

public class ArenaRollbackListener implements Listener {

    private final StormDuels plugin;

    public ArenaRollbackListener(StormDuels plugin) {
        this.plugin = plugin;
    }

    @SuppressWarnings("deprecation")
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        Player p = event.getPlayer();
        if (plugin.getSpectatorManager().isSpectating(p.getUniqueId())) {
            event.setCancelled(true);
            return;
        }
        Match match = plugin.getMatchManager().getMatch(p.getUniqueId());
        if (match == null) return;
        if (match.getState() != Match.MatchState.ACTIVE || !match.getKit().isBuildAllowed()
                || !match.getArena().isInside(event.getBlock().getLocation())) {
            event.setCancelled(true);
            return;
        }
        match.getArena().recordBlockIfAbsent(
                event.getBlock().getLocation(),
                event.getBlockReplacedState().getType(),
                event.getBlockReplacedState().getRawData()
        );
    }

    @SuppressWarnings("deprecation")
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Player p = event.getPlayer();
        if (plugin.getSpectatorManager().isSpectating(p.getUniqueId())) {
            event.setCancelled(true);
            return;
        }
        Match match = plugin.getMatchManager().getMatch(p.getUniqueId());
        if (match == null) return;
        if (match.getState() != Match.MatchState.ACTIVE || !match.getKit().isBuildAllowed()
                || !match.getArena().isInside(event.getBlock().getLocation())) {
            event.setCancelled(true);
            return;
        }
        Block b = event.getBlock();
        match.getArena().recordBlockIfAbsent(b.getLocation(), b.getType(), b.getData());
    }

    @SuppressWarnings("deprecation")
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFlow(BlockFromToEvent event) {
        Arena arena = plugin.getArenaManager().getArenaAt(event.getToBlock().getLocation());
        if (arena == null) return;
        if (arena.getState() != Arena.ArenaState.IN_USE) {
            event.setCancelled(true);
            return;
        }
        Block to = event.getToBlock();
        arena.recordBlockIfAbsent(to.getLocation(), to.getType(), to.getData());
    }

    @SuppressWarnings("deprecation")
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBucketEmpty(PlayerBucketEmptyEvent event) {
        Match match = plugin.getMatchManager().getMatch(event.getPlayer().getUniqueId());
        if (match == null) return;
        Block target = event.getBlockClicked().getRelative(event.getBlockFace());
        if (match.getState() != Match.MatchState.ACTIVE || !match.getKit().isBuildAllowed()
                || !match.getArena().isInside(target.getLocation())) {
            event.setCancelled(true);
            return;
        }
        match.getArena().recordBlockIfAbsent(target.getLocation(), target.getType(), target.getData());
    }

    @SuppressWarnings("deprecation")
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBucketFill(PlayerBucketFillEvent event) {
        Match match = plugin.getMatchManager().getMatch(event.getPlayer().getUniqueId());
        if (match == null) return;
        Block target = event.getBlockClicked();
        if (match.getState() != Match.MatchState.ACTIVE || !match.getKit().isBuildAllowed()
                || !match.getArena().isInside(target.getLocation())) {
            event.setCancelled(true);
            return;
        }
        match.getArena().recordBlockIfAbsent(target.getLocation(), target.getType(), target.getData());
    }

    @SuppressWarnings("deprecation")
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onExplode(EntityExplodeEvent event) {
        for (Block b : event.blockList()) {
            Arena arena = plugin.getArenaManager().getArenaAt(b.getLocation());
            if (arena != null && arena.getState() == Arena.ArenaState.IN_USE) {
                arena.recordBlockIfAbsent(b.getLocation(), b.getType(), b.getData());
            } else if (arena != null) {
                b.setType(Material.AIR);
            }
        }
    }
}
