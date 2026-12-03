package dev.stormduels.models;

import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;

import java.util.List;

public class Kit {

    private final String name;
    private final String displayName;
    private final ItemStack icon;
    private final boolean buildAllowed;
    private final boolean naturalRegen;
    private final boolean rankedEnabled;
    private final int hitDelay;
    private final ItemStack[] armor;
    private final ItemStack[] contents;
    private final List<PotionEffect> potionEffects;

    public Kit(String name, String displayName, ItemStack icon, boolean buildAllowed,
               boolean naturalRegen, boolean rankedEnabled, int hitDelay,
               ItemStack[] armor, ItemStack[] contents, List<PotionEffect> potionEffects) {
        this.name = name;
        this.displayName = displayName;
        this.icon = icon;
        this.buildAllowed = buildAllowed;
        this.naturalRegen = naturalRegen;
        this.rankedEnabled = rankedEnabled;
        this.hitDelay = hitDelay;
        this.armor = armor;
        this.contents = contents;
        this.potionEffects = potionEffects;
    }

    public String getName() { return name; }
    public String getDisplayName() { return displayName; }
    public ItemStack getIcon() { return icon.clone(); }
    public boolean isBuildAllowed() { return buildAllowed; }
    public boolean isNaturalRegen() { return naturalRegen; }
    public boolean isRankedEnabled() { return rankedEnabled; }
    public int getHitDelay() { return hitDelay; }
    public ItemStack[] getArmor() { return armor; }
    public ItemStack[] getContents() { return contents; }
    public List<PotionEffect> getPotionEffects() { return potionEffects; }
}
