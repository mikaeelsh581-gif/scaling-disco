package dev.stormduels.utils;

import dev.stormduels.StormDuels;
import org.bukkit.ChatColor;
import org.bukkit.configuration.ConfigurationSection;

public final class ColorUtil {

    private ColorUtil() {}

    public static String color(String input) {
        if (input == null) return "";
        return ChatColor.translateAlternateColorCodes('&', input);
    }

    public static int calculateNewElo(int playerElo, int opponentElo, boolean won, int kFactor) {
        double expected = 1.0 / (1.0 + Math.pow(10.0, (opponentElo - playerElo) / 400.0));
        double score = won ? 1.0 : 0.0;
        return Math.max(0, (int) Math.round(playerElo + kFactor * (score - expected)));
    }

    public static String getTierDisplay(int elo) {
        ConfigurationSection tiers = StormDuels.getInstance().getConfig().getConfigurationSection("elo.tiers");
        if (tiers == null) return color("&7Unranked");
        String bestDisplay = "&7Unranked";
        int bestMin = Integer.MIN_VALUE;
        for (String key : tiers.getKeys(false)) {
            int min = tiers.getInt(key + ".min", 0);
            if (elo >= min && min >= bestMin) {
                bestMin = min;
                bestDisplay = tiers.getString(key + ".display", key);
            }
        }
        return color(bestDisplay);
    }
}
