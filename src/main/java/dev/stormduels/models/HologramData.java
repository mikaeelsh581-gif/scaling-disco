package dev.stormduels.models;

import org.bukkit.Location;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class HologramData {

    private final String id;
    private final String kitName;
    private final Location location;
    private final Map<UUID, int[]> viewerEntityIds = new ConcurrentHashMap<>();

    public HologramData(String id, String kitName, Location location) {
        this.id = id;
        this.kitName = kitName;
        this.location = location;
    }

    public String getId() { return id; }
    public String getKitName() { return kitName; }
    public Location getLocation() { return location; }
    public Map<UUID, int[]> getViewerEntityIds() { return viewerEntityIds; }
}
