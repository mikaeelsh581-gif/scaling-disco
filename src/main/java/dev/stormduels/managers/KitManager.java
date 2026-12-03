package dev.stormduels.managers;

import dev.stormduels.StormDuels;
import dev.stormduels.models.Kit;
import dev.stormduels.models.PlayerStats;
import dev.stormduels.utils.ColorUtil;
import dev.stormduels.utils.InventorySerializer;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.*;

public class KitManager {

    private final StormDuels plugin;
    private final Map<String, Kit> kits = new LinkedHashMap<>();

    public KitManager(StormDuels plugin) {
        this.plugin = plugin;
    }

    public void loadKits() {
        kits.clear();
        FileConfiguration cfg = plugin.getConfigManager().getKitsConfig();
        ConfigurationSection sec = cfg.getConfigurationSection("kits");
        if (sec == null) return;

        for (String name : sec.getKeys(false)) {
            String path = "kits." + name + ".";
            String displayName = ColorUtil.color(cfg.getString(path + "display-name", name));
            ItemStack icon = parseSimpleIcon(cfg.getString(path + "icon", "DIAMOND_SWORD:0"));
            boolean buildAllowed = cfg.getBoolean(path + "build-allowed", false);
            boolean naturalRegen = cfg.getBoolean(path + "natural-regen", true);
            boolean rankedEnabled = cfg.getBoolean(path + "ranked-enabled", true);
            int hitDelay = cfg.getInt(path + "hit-delay", 20);

            ItemStack[] armor = new ItemStack[4];
            armor[3] = parseItem(cfg.getString(path + "armor.helmet"), 1);
            armor[2] = parseItem(cfg.getString(path + "armor.chestplate"), 1);
            armor[1] = parseItem(cfg.getString(path + "armor.leggings"), 1);
            armor[0] = parseItem(cfg.getString(path + "armor.boots"), 1);

            ItemStack[] contents = new ItemStack[36];
            ConfigurationSection itemsSec = cfg.getConfigurationSection(path + "items");
            if (itemsSec != null) {
                for (String slotKey : itemsSec.getKeys(false)) {
                    int slot = Integer.parseInt(slotKey);
                    if (slot >= 0 && slot < 36) {
                        contents[slot] = parseFullItem(itemsSec.getString(slotKey));
                    }
                }
            }

            List<PotionEffect> effects = new ArrayList<>();
            for (String effStr : cfg.getStringList(path + "potion-effects")) {
                String[] parts = effStr.split(":");
                PotionEffectType type = PotionEffectType.getByName(parts[0].toUpperCase());
                if (type != null) {
                    int amp = parts.length > 1 ? Integer.parseInt(parts[1]) : 0;
                    int dur = parts.length > 2 ? Integer.parseInt(parts[2]) * 20 : 999999;
                    effects.add(new PotionEffect(type, dur, amp, false, false));
                }
            }

            kits.put(name.toLowerCase(), new Kit(
                    name, displayName, icon, buildAllowed, naturalRegen, rankedEnabled, hitDelay, armor, contents, effects
            ));
        }
    }

    public void applyKit(Player player, Kit kit) {
        player.getInventory().clear();
        player.getInventory().setArmorContents(null);
        for (PotionEffect active : player.getActivePotionEffects()) {
            player.removePotionEffect(active.getType());
        }

        ItemStack[] armorCopy = new ItemStack[4];
        for (int i = 0; i < 4; i++) {
            if (kit.getArmor()[i] != null) armorCopy[i] = kit.getArmor()[i].clone();
        }
        player.getInventory().setArmorContents(armorCopy);

        ItemStack[] layout = null;
        PlayerStats stats = plugin.getDatabaseManager().getCachedStats(player.getUniqueId());
        if (stats != null) {
            String base64 = stats.getLayout(kit.getName());
            if (base64 != null) layout = InventorySerializer.fromBase64(base64);
        }
        if (layout == null) {
            layout = kit.getContents();
        }

        ItemStack[] contentsCopy = new ItemStack[36];
        for (int i = 0; i < 36 && i < layout.length; i++) {
            if (layout[i] != null) contentsCopy[i] = layout[i].clone();
        }
        player.getInventory().setContents(contentsCopy);

        for (PotionEffect effect : kit.getPotionEffects()) {
            player.addPotionEffect(effect);
        }
        player.setMaximumNoDamageTicks(kit.getHitDelay());
        player.updateInventory();
    }

    private ItemStack parseSimpleIcon(String raw) {
        String[] parts = raw.split(":");
        Material mat = Material.matchMaterial(parts[0]);
        if (mat == null) mat = Material.DIAMOND_SWORD;
        short data = parts.length > 1 ? Short.parseShort(parts[1]) : 0;
        return new ItemStack(mat, 1, data);
    }

    private ItemStack parseItem(String raw, int amount) {
        if (raw == null || raw.isEmpty()) return null;
        String[] parts = raw.split(":");
        Material mat = Material.matchMaterial(parts[0]);
        if (mat == null) return null;
        short data = parts.length > 1 ? Short.parseShort(parts[1]) : 0;
        ItemStack item = new ItemStack(mat, amount, data);
        if (parts.length > 2) applyEnchants(item, parts[2]);
        return item;
    }

    private ItemStack parseFullItem(String raw) {
        if (raw == null || raw.isEmpty()) return null;
        String[] parts = raw.split(":");
        Material mat = Material.matchMaterial(parts[0]);
        if (mat == null) return null;
        int amount = parts.length > 1 ? Integer.parseInt(parts[1]) : 1;
        short data = parts.length > 2 ? Short.parseShort(parts[2]) : 0;
        ItemStack item = new ItemStack(mat, amount, data);
        if (parts.length > 3) applyEnchants(item, parts[3]);
        return item;
    }

    private void applyEnchants(ItemStack item, String enchStr) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;
        for (String token : enchStr.split(",")) {
            String[] kv = token.split(":");
            Enchantment ench = Enchantment.getByName(kv[0].toUpperCase());
            if (ench != null && kv.length > 1) {
                meta.addEnchant(ench, Integer.parseInt(kv[1]), true);
            }
        }
        item.setItemMeta(meta);
    }

    public Kit getKit(String name) {
        if (name == null) return null;
        return kits.get(name.toLowerCase());
    }

    public Collection<Kit> getAllKits() {
        return kits.values();
    }
}
