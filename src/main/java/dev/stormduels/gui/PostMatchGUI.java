package dev.stormduels.gui;

import dev.stormduels.StormDuels;
import dev.stormduels.models.Match;
import dev.stormduels.utils.ItemBuilder;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

public class PostMatchGUI implements InventoryHolder {

    private final Inventory inventory;

    public PostMatchGUI(StormDuels plugin, Match.PostMatchSnapshot snapshot) {
        String title = plugin.getConfigManager().getRawMessage("gui.post-match-title")
                .replace("%player%", snapshot.getPlayerName());
        this.inventory = Bukkit.createInventory(this, 54, title);

        ItemStack[] contents = snapshot.getContents();
        for (int i = 0; i < 36 && i < contents.length; i++) {
            if (contents[i] != null) inventory.setItem(i, contents[i].clone());
        }

        ItemStack[] armor = snapshot.getArmor();
        for (int i = 0; i < 4 && i < armor.length; i++) {
            if (armor[i] != null) inventory.setItem(45 + i, armor[i].clone());
        }

        inventory.setItem(51, new ItemBuilder(Material.SPECKLED_MELON)
                .name("&cHealth: &f" + String.format("%.1f", snapshot.getHealth()) + " / 20.0")
                .build());
        inventory.setItem(52, new ItemBuilder(Material.POTION, 1, (short) 16421)
                .name("&dHealing Potions Remaining: &f" + snapshot.getPotionCount())
                .build());
    }

    public void open(Player player) {
        player.openInventory(inventory);
    }

    @Override
    public Inventory getInventory() { return inventory; }
}
