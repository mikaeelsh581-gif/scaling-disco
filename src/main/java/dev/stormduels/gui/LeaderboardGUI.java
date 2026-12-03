package dev.stormduels.gui;

import dev.stormduels.StormDuels;
import dev.stormduels.database.DatabaseManager;
import dev.stormduels.models.Kit;
import dev.stormduels.utils.ColorUtil;
import dev.stormduels.utils.ItemBuilder;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.List;

public class LeaderboardGUI implements InventoryHolder {

    private final Inventory inventory;

    public LeaderboardGUI(StormDuels plugin, Kit kit, List<DatabaseManager.LeaderboardEntry> entries) {
        String title = plugin.getConfigManager().getRawMessage("leaderboard.gui-title")
                .replace("%kit%", kit.getName());
        this.inventory = Bukkit.createInventory(this, 27, title);

        int[] slots = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21};
        for (int i = 0; i < entries.size() && i < slots.length; i++) {
            DatabaseManager.LeaderboardEntry e = entries.get(i);
            inventory.setItem(slots[i], new ItemBuilder(Material.SKULL_ITEM, 1, (short) 3)
                    .skullOwner(e.getUsername())
                    .name("&e#" + (i + 1) + " &f" + e.getUsername())
                    .lore(
                            "&7Elo: &b" + e.getElo(),
                            "&7Tier: " + ColorUtil.getTierDisplay(e.getElo())
                    )
                    .build());
        }
    }

    public void open(Player player) {
        player.openInventory(inventory);
    }

    @Override
    public Inventory getInventory() { return inventory; }
}
