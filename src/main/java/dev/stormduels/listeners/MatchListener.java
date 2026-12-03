package dev.stormduels.listeners;

import dev.stormduels.StormDuels;
import dev.stormduels.models.Match;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerPickupItemEvent;
import org.bukkit.projectiles.ProjectileSource;

public class MatchListener implements Listener {

    private final StormDuels plugin;

    public MatchListener(StormDuels plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        Player p = event.getPlayer();
        Match match = plugin.getMatchManager().getMatch(p.getUniqueId());
        if (match == null) return;

        if (match.getState() == Match.MatchState.STARTING) {
            Location from = event.getFrom();
            Location to = event.getTo();
            if (to != null && (from.getX() != to.getX() || from.getZ() != to.getZ())) {
                Location back = from.clone();
                back.setYaw(to.getYaw());
                back.setPitch(to.getPitch());
                event.setTo(back);
            }
            return;
        }

        if (match.getState() == Match.MatchState.ACTIVE && "Sumo".equalsIgnoreCase(match.getKit().getName())) {
            Material type = p.getLocation().getBlock().getType();
            if (type == Material.WATER || type == Material.STATIONARY_WATER) {
                plugin.getMatchManager().handleElimination(match, p, false);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player)) return;
        Player victim = (Player) event.getEntity();

        if (plugin.getSpectatorManager().isSpectating(victim.getUniqueId())) {
            event.setCancelled(true);
            return;
        }

        Match match = plugin.getMatchManager().getMatch(victim.getUniqueId());
        if (match == null) return;

        if (match.getState() != Match.MatchState.ACTIVE) {
            event.setCancelled(true);
            return;
        }

        if (event instanceof EntityDamageByEntityEvent) {
            EntityDamageByEntityEvent edbe = (EntityDamageByEntityEvent) event;
            Player attacker = resolveAttacker(edbe);
            if (attacker != null) {
                if (plugin.getSpectatorManager().isSpectating(attacker.getUniqueId())) {
                    event.setCancelled(true);
                    return;
                }
                if (match.isSameTeam(attacker.getUniqueId(), victim.getUniqueId())) {
                    event.setCancelled(true);
                    return;
                }
                match.addDamage(attacker.getUniqueId(), event.getFinalDamage());
            }
        }

        if (event.getCause() == EntityDamageEvent.DamageCause.VOID || victim.getHealth() - event.getFinalDamage() <= 0.0) {
            event.setCancelled(true);
            plugin.getMatchManager().handleElimination(match, victim, false);
        }
    }

    private Player resolveAttacker(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player) return (Player) event.getDamager();
        if (event.getDamager() instanceof Projectile) {
            ProjectileSource src = ((Projectile) event.getDamager()).getShooter();
            if (src instanceof Player) return (Player) src;
        }
        return null;
    }

    @EventHandler
    public void onRegen(EntityRegainHealthEvent event) {
        if (!(event.getEntity() instanceof Player)) return;
        Match match = plugin.getMatchManager().getMatch(event.getEntity().getUniqueId());
        if (match != null && !match.getKit().isNaturalRegen()
                && event.getRegainReason() == EntityRegainHealthEvent.RegainReason.SATIATED) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onFood(FoodLevelChangeEvent event) {
        if (!(event.getEntity() instanceof Player)) return;
        Player p = (Player) event.getEntity();
        if (plugin.getSpectatorManager().isSpectating(p.getUniqueId())) {
            event.setCancelled(true);
            return;
        }
        Match match = plugin.getMatchManager().getMatch(p.getUniqueId());
        if (match != null && "Sumo".equalsIgnoreCase(match.getKit().getName())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        Player p = event.getPlayer();
        if (plugin.getSpectatorManager().isSpectating(p.getUniqueId())) {
            event.setCancelled(true);
            if (p.getInventory().getItemInHand() != null
                    && p.getInventory().getItemInHand().getType() == Material.BED) {
                plugin.getSpectatorManager().stopSpectating(p, true);
            }
            return;
        }
        Match match = plugin.getMatchManager().getMatch(p.getUniqueId());
        if (match != null && match.getState() == Match.MatchState.STARTING
                && p.getInventory().getItemInHand() != null
                && p.getInventory().getItemInHand().getType() == Material.ENDER_PEARL) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        if (plugin.getSpectatorManager().isSpectating(event.getPlayer().getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPickup(PlayerPickupItemEvent event) {
        if (plugin.getSpectatorManager().isSpectating(event.getPlayer().getUniqueId())) {
            event.setCancelled(true);
        }
    }
}
