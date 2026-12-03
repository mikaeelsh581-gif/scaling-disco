package dev.stormduels.gui;

import dev.stormduels.StormDuels;
import dev.stormduels.models.Match;
import dev.stormduels.utils.ItemBuilder;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.HashMap;
import java.util.Map;

public class SpectateGUI implements InventoryHolder {

    private final Inventory inventory;
    private final Map<Integer, Match> slotMatchMap = new HashMap<>();

    public SpectateGUI(StormDuels plugin) {
        this.inventory = Bukkit.createInventory(this, 54,
                plugin.getConfigManager().getRawMessage("spectate.gui-title"));
        int slot = 0;
        for (Match match : plugin.getMatchManager().getActiveMatches()) {
            if (slot >= 54) break;
            String p1 = Bukkit.getOfflinePlayer(match.getTeam1().get(0)).getName();
            String p2 = Bukkit.getOfflinePlayer(match.getTeam2().get(0)).getName();
            long elapsed = match.getStartTimeMillis() == 0 ? 0
                    : (System.currentTimeMillis() - match.getStartTimeMillis()) / 1000L;

            inventory.setItem(slot, new ItemBuilder(Material.SKULL_ITEM, 1, (short) 3)
                    .skullOwner(p1)
                    .name("&b" + p1 + " &7vs &b" + p2)
                    .lore(
                            "&7Kit: " + match.getKit().getDisplayName(),
                            "&7Duration: &e" + elapsed + "s",
                            "",
                            "&aClick to spectate!"
                    )
                    .build());
            slotMatchMap.put(slot, match);
            slot++;
        }
    }

    public void open(Player player) {
        player.openInventory(inventory);
    }

    public Match getMatchAt(int slot) { return slotMatchMap.get(slot); }

    @Override
    public Inventory getInventory() { return inventory; }
}
