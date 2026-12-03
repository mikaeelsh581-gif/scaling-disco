package dev.stormduels.gui;

import dev.stormduels.StormDuels;
import dev.stormduels.models.Kit;
import dev.stormduels.utils.ItemBuilder;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;

public class QueueGUI implements InventoryHolder {

    private final StormDuels plugin;
    private final Inventory inventory;
    private final boolean ranked;
    private final boolean twoVsTwo;
    private final Map<Integer, Kit> slotKitMap = new HashMap<>();

    public QueueGUI(StormDuels plugin, boolean ranked, boolean twoVsTwo) {
        this.plugin = plugin;
        this.ranked = ranked;
        this.twoVsTwo = twoVsTwo;
        String title = plugin.getConfigManager().getRawMessage("gui.queue-title")
                + " §7(" + (ranked ? "Ranked" : "Unranked") + " " + (twoVsTwo ? "2v2" : "1v1") + ")";
        this.inventory = Bukkit.createInventory(this, 36, title);
        populate();
    }

    private void populate() {
        int slot = 10;
        for (Kit kit : plugin.getKitManager().getAllKits()) {
            if (ranked && !kit.isRankedEnabled()) continue;
            if (slot == 17) slot = 19;
            if (slot >= 26) break;

            int inQueue = plugin.getQueueManager().getQueueCount(kit.getName(), ranked, twoVsTwo);
            int inFight = plugin.getMatchManager().getInFightCount(kit.getName(), ranked, twoVsTwo);

            ItemStack icon = new ItemBuilder(kit.getIcon())
                    .name(kit.getDisplayName())
                    .lore(
                            "&7In Queue: &e" + inQueue,
                            "&7In Fight: &a" + inFight,
                            "",
                            "&aClick to join queue!"
                    )
                    .hideFlags()
                    .build();

            inventory.setItem(slot, icon);
            slotKitMap.put(slot, kit);
            slot++;
        }

        inventory.setItem(30, new ItemBuilder(ranked ? Material.DIAMOND_SWORD : Material.IRON_SWORD)
                .name(ranked ? "&bMode: &aRanked" : "&bMode: &eUnranked")
                .lore("&7Click to toggle Ranked/Unranked")
                .build());
        inventory.setItem(32, new ItemBuilder(twoVsTwo ? Material.GOLD_HELMET : Material.SKULL_ITEM)
                .name(twoVsTwo ? "&bSize: &d2v2" : "&bSize: &a1v1")
                .lore("&7Click to toggle 1v1 / 2v2")
                .build());
    }

    public void open(Player player) {
        player.openInventory(inventory);
    }

    public boolean isRanked() { return ranked; }
    public boolean isTwoVsTwo() { return twoVsTwo; }
    public Kit getKitAt(int slot) { return slotKitMap.get(slot); }

    @Override
    public Inventory getInventory() { return inventory; }
}
