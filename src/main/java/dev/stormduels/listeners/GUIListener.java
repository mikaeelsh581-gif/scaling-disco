package dev.stormduels.listeners;

import dev.stormduels.StormDuels;
import dev.stormduels.gui.*;
import dev.stormduels.models.Kit;
import dev.stormduels.models.Match;
import dev.stormduels.models.PlayerStats;
import dev.stormduels.utils.InventorySerializer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

public class GUIListener implements Listener {

    private final StormDuels plugin;

    public GUIListener(StormDuels plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        Player player = (Player) event.getWhoClicked();
        InventoryHolder holder = event.getInventory().getHolder();

        if (holder instanceof QueueGUI) {
            event.setCancelled(true);
            if (event.getRawSlot() >= event.getInventory().getSize()) return;
            QueueGUI gui = (QueueGUI) holder;
            if (event.getRawSlot() == 30) {
                new QueueGUI(plugin, !gui.isRanked(), gui.isTwoVsTwo()).open(player);
                return;
            }
            if (event.getRawSlot() == 32) {
                new QueueGUI(plugin, gui.isRanked(), !gui.isTwoVsTwo()).open(player);
                return;
            }
            Kit kit = gui.getKitAt(event.getRawSlot());
            if (kit != null) {
                player.closeInventory();
                plugin.getQueueManager().joinQueue(player, kit, gui.isRanked(), gui.isTwoVsTwo());
            }
            return;
        }

        if (holder instanceof KitEditorGUI) {
            KitEditorGUI gui = (KitEditorGUI) holder;
            int raw = event.getRawSlot();
            if (raw >= 54 || event.isShiftClick()) {
                event.setCancelled(true);
                return;
            }
            if (raw >= 36) {
                event.setCancelled(true);
                if (raw == 45) {
                    ItemStack[] layout = new ItemStack[36];
                    for (int i = 0; i < 36; i++) layout[i] = event.getInventory().getItem(i);
                    String encoded = InventorySerializer.toBase64(layout);
                    PlayerStats stats = plugin.getDatabaseManager().getCachedStats(player.getUniqueId());
                    if (stats != null) stats.setLayout(gui.getKit().getName(), encoded);
                    plugin.getDatabaseManager().saveKitLayoutAsync(player.getUniqueId(), gui.getKit().getName(), encoded);
                    player.closeInventory();
                    player.sendMessage(plugin.getConfigManager().getMessage("kiteditor.saved")
                            .replace("%kit%", gui.getKit().getDisplayName()));
                } else if (raw == 49) {
                    PlayerStats stats = plugin.getDatabaseManager().getCachedStats(player.getUniqueId());
                    if (stats != null) stats.setLayout(gui.getKit().getName(), null);
                    plugin.getDatabaseManager().saveKitLayoutAsync(player.getUniqueId(), gui.getKit().getName(), null);
                    player.closeInventory();
                    player.sendMessage(plugin.getConfigManager().getMessage("kiteditor.reset")
                            .replace("%kit%", gui.getKit().getDisplayName()));
                } else if (raw == 53) {
                    player.closeInventory();
                }
            }
            return;
        }

        if (holder instanceof SpectateGUI) {
            event.setCancelled(true);
            Match match = ((SpectateGUI) holder).getMatchAt(event.getRawSlot());
            if (match != null) {
                player.closeInventory();
                plugin.getSpectatorManager().startSpectating(player, match);
            }
            return;
        }

        if (holder instanceof PostMatchGUI || holder instanceof LeaderboardGUI) {
            event.setCancelled(true);
        }
    }
}
