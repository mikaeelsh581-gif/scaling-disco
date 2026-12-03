package dev.stormduels.models;

import org.bukkit.Location;
import org.bukkit.Material;

import java.util.LinkedHashMap;
import java.util.Map;

public class Arena {

    public enum ArenaState {
        READY, IN_USE, RESETTING
    }

    public static class BlockKey {
        private final int x, y, z;

        public BlockKey(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        public int getX() { return x; }
        public int getY() { return y; }
        public int getZ() { return z; }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof BlockKey)) return false;
            BlockKey that = (BlockKey) o;
            return x == that.x && y == that.y && z == that.z;
        }

        @Override
        public int hashCode() {
            int result = x;
            result = 31 * result + y;
            result = 31 * result + z;
            return result;
        }
    }

    public static class BlockSnapshot {
        private final Location location;
        private final Material material;
        private final byte data;

        public BlockSnapshot(Location location, Material material, byte data) {
            this.location = location;
            this.material = material;
            this.data = data;
        }

        public Location getLocation() { return location; }
        public Material getMaterial() { return material; }
        public byte getData() { return data; }
    }

    private final String name;
    private Location pos1;
    private Location pos2;
    private Location spawn1;
    private Location spawn2;
    private Location spectatorSpawn;
    private String kitType = "any";
    private boolean enabled = false;
    private ArenaState state = ArenaState.READY;
    private final Map<BlockKey, BlockSnapshot> modifiedBlocks = new LinkedHashMap<>();

    public Arena(String name) {
        this.name = name;
    }

    public boolean isSetupComplete() {
        return pos1 != null && pos2 != null && spawn1 != null && spawn2 != null && spectatorSpawn != null;
    }

    public boolean isInside(Location loc) {
        if (pos1 == null || pos2 == null || loc == null || loc.getWorld() == null) return false;
        if (!loc.getWorld().equals(pos1.getWorld())) return false;
        double minX = Math.min(pos1.getX(), pos2.getX());
        double maxX = Math.max(pos1.getX(), pos2.getX());
        double minY = Math.min(pos1.getY(), pos2.getY());
        double maxY = Math.max(pos1.getY(), pos2.getY());
        double minZ = Math.min(pos1.getZ(), pos2.getZ());
        double maxZ = Math.max(pos1.getZ(), pos2.getZ());
        return loc.getX() >= minX && loc.getX() <= maxX
                && loc.getY() >= minY && loc.getY() <= maxY
                && loc.getZ() >= minZ && loc.getZ() <= maxZ;
    }

    public void recordBlockIfAbsent(Location loc, Material mat, byte data) {
        BlockKey key = new BlockKey(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
        modifiedBlocks.putIfAbsent(key, new BlockSnapshot(loc.clone(), mat, data));
    }

    public String getName() { return name; }
    public Location getPos1() { return pos1; }
    public void setPos1(Location pos1) { this.pos1 = pos1; }
    public Location getPos2() { return pos2; }
    public void setPos2(Location pos2) { this.pos2 = pos2; }
    public Location getSpawn1() { return spawn1; }
    public void setSpawn1(Location spawn1) { this.spawn1 = spawn1; }
    public Location getSpawn2() { return spawn2; }
    public void setSpawn2(Location spawn2) { this.spawn2 = spawn2; }
    public Location getSpectatorSpawn() { return spectatorSpawn; }
    public void setSpectatorSpawn(Location spectatorSpawn) { this.spectatorSpawn = spectatorSpawn; }
    public String getKitType() { return kitType; }
    public void setKitType(String kitType) { this.kitType = kitType; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public ArenaState getState() { return state; }
    public void setState(ArenaState state) { this.state = state; }
    public Map<BlockKey, BlockSnapshot> getModifiedBlocks() { return modifiedBlocks; }
}
