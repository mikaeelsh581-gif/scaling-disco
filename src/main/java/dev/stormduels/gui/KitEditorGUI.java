package dev.stormduels.gui;

import dev.stormduels.StormDuels;
import dev.stormduels.models.Kit;
import dev.stormduels.models.PlayerStats;
import dev.stormduels.utils.InventorySerializer;
import dev.stormduels.utils.ItemBuilder;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

public class KitEditorGUI implements InventoryHolder {

    private final StormDuels plugin;
    private final Kit kit;
    private final Inventory inventory;

    public KitEditorGUI(StormDuels plugin, Player player, Kit kit) {
        this.plugin = plugin;
        this.kit = kit;
        String title = plugin.getConfigManager().getRawMessage("kiteditor.title")
                .replace("%kit%", kit.getName());
        this.inventory = Bukkit.createInventory(this, 54, title);
        populate(player);
    }

    private void populate(Player player) {
        ItemStack[] layout = null;
        PlayerStats stats = plugin.getDatabaseManager().getCachedStats(player.getUniqueId());
        if (stats != null) {
            String base64 = stats.getLayout(kit.getName());
            if (base64 != null) layout = InventorySerializer.fromBase64(base64);
        }
        if (layout == null) layout = kit.getContents();

        for (int i = 0; i < 36 && i < layout.length; i++) {
            if (layout[i] != null) inventory.setItem(i, layout[i].clone());
        }

        ItemStack glass = new ItemBuilder(Material.STAINED_GLASS_PANE, 1, (short) 7).name(" ").build();
        for (int i = 36; i < 45; i++) {
            inventory.setItem(i, glass);
        }

        inventory.setItem(45, new ItemBuilder(Material.EMERALD_BLOCK)
                .name("&a&lSave Layout")
                .lore("&7Saves slots 1-36 for " + kit.getDisplayName())
                .build());
        inventory.setItem(49, new ItemBuilder(Material.REDSTONE_BLOCK)
                .name("&e&lReset to Default")
                .lore("&7Restores the default kit layout")
                .build());
        inventory.setItem(53, new ItemBuilder(Material.BARRIER)
                .name("&c&lCancel")
                .build());
    }

    public void open(Player player) {
        player.openInventory(inventory);
    }

    public Kit getKit() { return kit; }

    @Override
    public Inventory getInventory() { return inventory; }
}
