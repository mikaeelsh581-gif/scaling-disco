package dev.stormduels.nms;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class NMSUtil {

    private static String version;
    private static Class<?> craftPlayerClass;
    private static Method getHandleMethod;
    private static Field playerConnectionField;
    private static Method sendPacketMethod;
    private static Field pingField;

    private static Class<?> iChatBaseComponentClass;
    private static Method chatSerializerA;

    private static Class<?> packetTitleClass;
    private static Class<?> enumTitleActionClass;
    private static Constructor<?> titleTimesConstructor;
    private static Constructor<?> titleActionConstructor;

    private static Class<?> packetChatClass;
    private static Constructor<?> chatPacketConstructor;

    private static Class<?> packetParticlesClass;
    private static Class<?> enumParticleClass;
    private static Constructor<?> particleConstructor;

    private static Class<?> craftWorldClass;
    private static Method craftWorldGetHandle;
    private static Class<?> nmsWorldClass;
    private static Class<?> entityLivingClass;
    private static Class<?> entityClass;
    private static Class<?> dataWatcherClass;

    private static Class<?> entityWitherClass;
    private static Constructor<?> witherConstructor;
    private static Class<?> entityArmorStandClass;
    private static Constructor<?> armorStandConstructor;

    private static Class<?> packetSpawnLivingClass;
    private static Constructor<?> spawnLivingConstructor;
    private static Class<?> packetTeleportClass;
    private static Constructor<?> teleportConstructor;
    private static Class<?> packetMetadataClass;
    private static Constructor<?> metadataConstructor;
    private static Class<?> packetDestroyClass;
    private static Constructor<?> destroyConstructor;

    private static final Map<UUID, Object> activeBossBars = new ConcurrentHashMap<>();

    private NMSUtil() {}

    public static void init() {
        try {
            String pkg = Bukkit.getServer().getClass().getPackage().getName();
            version = pkg.substring(pkg.lastIndexOf('.') + 1);

            craftPlayerClass = getOBC("entity.CraftPlayer");
            getHandleMethod = craftPlayerClass.getMethod("getHandle");
            Class<?> entityPlayerClass = getNMS("EntityPlayer");
            playerConnectionField = entityPlayerClass.getField("playerConnection");
            pingField = entityPlayerClass.getField("ping");
            Class<?> playerConnectionClass = getNMS("PlayerConnection");
            Class<?> packetClass = getNMS("Packet");
            sendPacketMethod = playerConnectionClass.getMethod("sendPacket", packetClass);

            iChatBaseComponentClass = getNMS("IChatBaseComponent");
            Class<?> chatSerializerClass = getNMS("IChatBaseComponent$ChatSerializer");
            chatSerializerA = chatSerializerClass.getMethod("a", String.class);

            packetTitleClass = getNMS("PacketPlayOutTitle");
            enumTitleActionClass = getNMS("PacketPlayOutTitle$EnumTitleAction");
            titleTimesConstructor = packetTitleClass.getConstructor(int.class, int.class, int.class);
            titleActionConstructor = packetTitleClass.getConstructor(enumTitleActionClass, iChatBaseComponentClass);

            packetChatClass = getNMS("PacketPlayOutChat");
            chatPacketConstructor = packetChatClass.getConstructor(iChatBaseComponentClass, byte.class);

            packetParticlesClass = getNMS("PacketPlayOutWorldParticles");
            enumParticleClass = getNMS("EnumParticle");
            particleConstructor = packetParticlesClass.getConstructor(
                    enumParticleClass, boolean.class,
                    float.class, float.class, float.class,
                    float.class, float.class, float.class,
                    float.class, int.class, int[].class
            );

            craftWorldClass = getOBC("CraftWorld");
            craftWorldGetHandle = craftWorldClass.getMethod("getHandle");
            nmsWorldClass = getNMS("World");
            entityClass = getNMS("Entity");
            entityLivingClass = getNMS("EntityLiving");
            dataWatcherClass = getNMS("DataWatcher");

            entityWitherClass = getNMS("EntityWither");
            witherConstructor = entityWitherClass.getConstructor(nmsWorldClass);

            entityArmorStandClass = getNMS("EntityArmorStand");
            armorStandConstructor = entityArmorStandClass.getConstructor(nmsWorldClass);

            packetSpawnLivingClass = getNMS("PacketPlayOutSpawnEntityLiving");
            spawnLivingConstructor = packetSpawnLivingClass.getConstructor(entityLivingClass);

            packetTeleportClass = getNMS("PacketPlayOutEntityTeleport");
            teleportConstructor = packetTeleportClass.getConstructor(entityClass);

            packetMetadataClass = getNMS("PacketPlayOutEntityMetadata");
            metadataConstructor = packetMetadataClass.getConstructor(int.class, dataWatcherClass, boolean.class);

            packetDestroyClass = getNMS("PacketPlayOutEntityDestroy");
            destroyConstructor = packetDestroyClass.getConstructor(int[].class);
        } catch (Exception e) {
            Bukkit.getLogger().severe("[StormDuels] Failed to initialize NMSUtil for " + version);
            e.printStackTrace();
        }
    }

    private static Class<?> getNMS(String name) throws ClassNotFoundException {
        return Class.forName("net.minecraft.server." + version + "." + name);
    }

    private static Class<?> getOBC(String name) throws ClassNotFoundException {
        return Class.forName("org.bukkit.craftbukkit." + version + "." + name);
    }

    private static Object toChatComponent(String text) throws Exception {
        String escaped = text.replace("\\", "\\\\").replace("\"", "\\\"");
        return chatSerializerA.invoke(null, "{\"text\":\"" + escaped + "\"}");
    }

    public static void sendPacket(Player player, Object packet) {
        if (player == null || !player.isOnline() || packet == null) return;
        try {
            Object handle = getHandleMethod.invoke(player);
            Object connection = playerConnectionField.get(handle);
            sendPacketMethod.invoke(connection, packet);
        } catch (Exception ignored) {
        }
    }

    public static int getPing(Player player) {
        if (player == null || !player.isOnline()) return 0;
        try {
            Object handle = getHandleMethod.invoke(player);
            return pingField.getInt(handle);
        } catch (Exception e) {
            return 0;
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void sendTitle(Player player, String title, String subtitle, int fadeIn, int stay, int fadeOut) {
        try {
            Object timesPacket = titleTimesConstructor.newInstance(fadeIn, stay, fadeOut);
            sendPacket(player, timesPacket);

            if (title != null) {
                Object titleEnum = Enum.valueOf((Class<Enum>) enumTitleActionClass, "TITLE");
                sendPacket(player, titleActionConstructor.newInstance(titleEnum, toChatComponent(title)));
            }
            if (subtitle != null) {
                Object subEnum = Enum.valueOf((Class<Enum>) enumTitleActionClass, "SUBTITLE");
                sendPacket(player, titleActionConstructor.newInstance(subEnum, toChatComponent(subtitle)));
            }
        } catch (Exception ignored) {
        }
    }

    public static void sendActionBar(Player player, String message) {
        try {
            Object packet = chatPacketConstructor.newInstance(toChatComponent(message), (byte) 2);
            sendPacket(player, packet);
        } catch (Exception ignored) {
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void sendParticle(Player player, String particleName, Location loc,
                                    float ox, float oy, float oz, float speed, int count) {
        try {
            Object particleEnum = Enum.valueOf((Class<Enum>) enumParticleClass, particleName);
            Object packet = particleConstructor.newInstance(
                    particleEnum, true,
                    (float) loc.getX(), (float) loc.getY(), (float) loc.getZ(),
                    ox, oy, oz, speed, count, new int[0]
            );
            sendPacket(player, packet);
        } catch (Exception ignored) {
        }
    }

    public static void setBossBar(Player player, String text, float healthPercent) {
        if (player == null || !player.isOnline()) return;
        try {
            Location targetLoc = player.getEyeLocation().clone()
                    .add(player.getEyeLocation().getDirection().normalize().multiply(32));

            Object wither = activeBossBars.get(player.getUniqueId());
            float hp = Math.max(1.0f, Math.min(300.0f, healthPercent * 300.0f));

            if (wither == null) {
                Object nmsWorld = craftWorldGetHandle.invoke(player.getWorld());
                wither = witherConstructor.newInstance(nmsWorld);
                setEntityLocation(wither, targetLoc);
                entityWitherClass.getMethod("setCustomName", String.class).invoke(wither, text);
                entityWitherClass.getMethod("setCustomNameVisible", boolean.class).invoke(wither, true);
                entityWitherClass.getMethod("setInvisible", boolean.class).invoke(wither, true);
                entityWitherClass.getMethod("setHealth", float.class).invoke(wither, hp);

                activeBossBars.put(player.getUniqueId(), wither);
                sendPacket(player, spawnLivingConstructor.newInstance(wither));
            } else {
                setEntityLocation(wither, targetLoc);
                entityWitherClass.getMethod("setCustomName", String.class).invoke(wither, text);
                entityWitherClass.getMethod("setHealth", float.class).invoke(wither, hp);

                int id = (int) entityClass.getMethod("getId").invoke(wither);
                Object dw = entityClass.getMethod("getDataWatcher").invoke(wither);
                sendPacket(player, teleportConstructor.newInstance(wither));
                sendPacket(player, metadataConstructor.newInstance(id, dw, true));
            }
        } catch (Exception ignored) {
        }
    }

    public static void removeBossBar(Player player) {
        if (player == null) return;
        Object wither = activeBossBars.remove(player.getUniqueId());
        if (wither != null) {
            try {
                int id = (int) entityClass.getMethod("getId").invoke(wither);
                sendPacket(player, destroyConstructor.newInstance((Object) new int[]{id}));
            } catch (Exception ignored) {
            }
        }
    }

    public static int spawnHologramLine(Player viewer, Location loc, String text) {
        try {
            World world = loc.getWorld();
            if (world == null) return -1;
            Object nmsWorld = craftWorldGetHandle.invoke(world);
            Object stand = armorStandConstructor.newInstance(nmsWorld);
            setEntityLocation(stand, loc);
            entityArmorStandClass.getMethod("setCustomName", String.class).invoke(stand, text);
            entityArmorStandClass.getMethod("setCustomNameVisible", boolean.class).invoke(stand, true);
            entityArmorStandClass.getMethod("setInvisible", boolean.class).invoke(stand, true);
            entityArmorStandClass.getMethod("setGravity", boolean.class).invoke(stand, false);
            entityArmorStandClass.getMethod("setBasePlate", boolean.class).invoke(stand, false);
            entityArmorStandClass.getMethod("setSmall", boolean.class).invoke(stand, true);

            sendPacket(viewer, spawnLivingConstructor.newInstance(stand));
            return (int) entityClass.getMethod("getId").invoke(stand);
        } catch (Exception e) {
            return -1;
        }
    }

    public static void destroyEntities(Player viewer, int[] entityIds) {
        if (viewer == null || !viewer.isOnline() || entityIds == null || entityIds.length == 0) return;
        try {
            sendPacket(viewer, destroyConstructor.newInstance((Object) entityIds));
        } catch (Exception ignored) {
        }
    }

    private static void setEntityLocation(Object entity, Location loc) throws Exception {
        entityClass.getMethod("setLocation", double.class, double.class, double.class, float.class, float.class)
                .invoke(entity, loc.getX(), loc.getY(), loc.getZ(), loc.getYaw(), loc.getPitch());
    }
}
