package it.itzcrih.coralwinter.utils;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

/**
 * <a href="https://github.com/itzCrih/CoralWinter">CoralWinter</a>
 * This code is made by
 * @author itzCrih
 */

public final class Compat {

    private static final boolean FLATTENED = findClass("org.bukkit.block.data.BlockData") != null;
    private static final Class<?> PARTICLE = findClass("org.bukkit.Particle");
    private static final Map<String, Object> CONSTANTS = new HashMap<>();

    private Compat() {
    }

    public enum Audio {
        LEVEL_UP("LEVEL_UP", "ENTITY_PLAYER_LEVELUP"),
        CHEST_OPEN("CHEST_OPEN", "BLOCK_CHEST_OPEN"),
        NOTE_BASS("NOTE_BASS", "BLOCK_NOTE_BLOCK_BASS", "BLOCK_NOTE_BASS"),
        NOTE_HARP("NOTE_PIANO", "BLOCK_NOTE_BLOCK_HARP", "BLOCK_NOTE_HARP"),
        DIG_SNOW("DIG_SNOW", "BLOCK_SNOW_BREAK"),
        STEP_SNOW("STEP_SNOW", "BLOCK_SNOW_STEP"),
        ARROW_HIT("ARROW_HIT", "ENTITY_ARROW_HIT"),
        SHOOT_ARROW("SHOOT_ARROW", "ENTITY_ARROW_SHOOT"),
        EXPLODE("EXPLODE", "ENTITY_GENERIC_EXPLODE");

        private final String[] names;

        Audio(String... names) {
            this.names = names;
        }
    }

    public enum Visual {
        SNOWFALL("SNOW_SHOVEL", "SNOWFLAKE", "SNOW_SHOVEL"),
        SNOW_BURST("SNOWBALL_BREAK", "ITEM_SNOWBALL", "SNOWBALL", "SNOW_SHOVEL"),
        FLAME("FLAME", "FLAME"),
        EXPLOSION("EXPLOSION_HUGE", "EXPLOSION_EMITTER", "EXPLOSION_HUGE");

        private final String legacy;
        private final String[] names;

        Visual(String legacy, String... names) {
            this.legacy = legacy;
            this.names = names;
        }
    }

    public static Material material(String name) {
        if (name == null) return null;

        String upper = name.trim().toUpperCase();
        String[] candidates = {
                upper,
                upper.replace("SPADE", "SHOVEL").replace("WOOD_", "WOODEN_").replace("GOLD_", "GOLDEN_"),
                upper.replace("SHOVEL", "SPADE").replace("WOODEN_", "WOOD_").replace("GOLDEN_SPADE", "GOLD_SPADE"),
                upper.replace("SNOW_BALL", "SNOWBALL"),
                upper.replace("SNOWBALL", "SNOW_BALL"),
                upper.replace("FIREWORK_ROCKET", "FIREWORK")
        };
        for (String candidate : candidates) {
            Material material = Material.getMaterial(candidate);
            if (material != null) return material;
        }
        return Material.matchMaterial(name);
    }

    public static Material snowball() {
        return material("SNOWBALL");
    }

    @SuppressWarnings("deprecation")
    public static ItemStack dye(int amount, String modernName, int legacyData) {
        Material modern = Material.getMaterial(modernName);
        if (modern != null) return new ItemStack(modern, amount);
        return new ItemStack(Material.getMaterial("INK_SACK"), amount, (short) legacyData);
    }

    public static void play(Player player, Audio audio, float pitch) {
        Sound sound = sound(audio.names);
        if (sound != null) player.playSound(player.getLocation(), sound, 1.0f, pitch);
    }

    public static void play(Location location, Audio audio, float volume, float pitch) {
        Sound sound = sound(audio.names);
        if (sound != null) location.getWorld().playSound(location, sound, volume, pitch);
    }

    public static boolean play(Player player, String soundName, float pitch) {
        Sound sound = sound(soundName.toUpperCase());
        if (sound == null) {
            for (Audio audio : Audio.values()) {
                for (String name : audio.names) {
                    if (name.equalsIgnoreCase(soundName)) sound = sound(audio.names);
                }
            }
        }
        if (sound == null) return false;

        player.playSound(player.getLocation(), sound, 1.0f, pitch);
        return true;
    }

    public static void show(Location location, Visual visual, float offsetX, float offsetY, float offsetZ, float speed, int count) {
        World world = location.getWorld();
        if (PARTICLE == null) {
            world.spigot().playEffect(location, Effect.valueOf(visual.legacy), 0, 0, offsetX, offsetY, offsetZ, speed, count, 32);
            return;
        }
        spawn(World.class, world, location, visual, offsetX, offsetY, offsetZ, speed, count);
    }

    public static void show(Player viewer, Location location, Visual visual, float offsetX, float offsetY, float offsetZ, float speed, int count) {
        if (PARTICLE == null) {
            viewer.spigot().playEffect(location, Effect.valueOf(visual.legacy), 0, 0, offsetX, offsetY, offsetZ, speed, count, 32);
            return;
        }
        spawn(Player.class, viewer, location, visual, offsetX, offsetY, offsetZ, speed, count);
    }

    public static int snowLayers(Block block) {
        if (block.getType() != Material.SNOW) return 0;
        if (!FLATTENED) return legacyData(block) + 1;

        Object data = call(Block.class, block, "getBlockData");
        return (Integer) call(findClass("org.bukkit.block.data.type.Snow"), data, "getLayers");
    }

    public static void setSnow(Block block, int layers) {
        if (!FLATTENED) {
            setLegacy(block, Material.SNOW, (byte) (layers - 1));
            return;
        }

        Object data = call(Material.class, Material.SNOW, "createBlockData");
        invoke(method(findClass("org.bukkit.block.data.type.Snow"), "setLayers", int.class), data, layers);
        setBlockData(block, data);
    }

    public static Object capture(Block block) {
        if (FLATTENED) return call(Block.class, block, "getBlockData");
        return new Object[]{block.getType(), legacyData(block)};
    }

    public static void restore(Block block, Object snapshot) {
        if (FLATTENED) {
            setBlockData(block, snapshot);
            return;
        }
        Object[] legacy = (Object[]) snapshot;
        setLegacy(block, (Material) legacy[0], (Byte) legacy[1]);
    }

    public static int minHeight(World world) {
        try {
            return (Integer) World.class.getMethod("getMinHeight").invoke(world);
        } catch (NoSuchMethodException e) {
            return 0;
        } catch (IllegalAccessException | InvocationTargetException e) {
            throw new IllegalStateException(e);
        }
    }

    public static void setUnbreakable(ItemMeta meta) {
        try {
            ItemMeta.class.getMethod("setUnbreakable", boolean.class).invoke(meta, true);
        } catch (NoSuchMethodException e) {
            Object spigot = call(ItemMeta.class, meta, "spigot");
            invoke(method(method(ItemMeta.class, "spigot").getReturnType(), "setUnbreakable", boolean.class), spigot, true);
        } catch (IllegalAccessException | InvocationTargetException e) {
            throw new IllegalStateException(e);
        }
    }

    public static void addGlow(ItemMeta meta, int level) {
        Object enchantment = constant(Enchantment.class, "UNBREAKING", "DURABILITY");
        if (enchantment != null) meta.addEnchant((Enchantment) enchantment, level, true);
    }

    public static ItemStack[] storageContents(Player player) {
        try {
            Method method = org.bukkit.inventory.Inventory.class.getMethod("getStorageContents");
            return (ItemStack[]) method.invoke(player.getInventory());
        } catch (NoSuchMethodException e) {
            return player.getInventory().getContents();
        } catch (IllegalAccessException | InvocationTargetException e) {
            throw new IllegalStateException(e);
        }
    }

    public static boolean isMainHand(org.bukkit.event.player.PlayerInteractEvent event) {
        try {
            Object hand = org.bukkit.event.player.PlayerInteractEvent.class.getMethod("getHand").invoke(event);
            return hand == null || hand.toString().equals("HAND");
        } catch (NoSuchMethodException e) {
            return true;
        } catch (IllegalAccessException | InvocationTargetException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Sound sound(String... names) {
        return (Sound) constant(Sound.class, names);
    }

    private static Object constant(Class<?> type, String... names) {
        String key = type.getName() + String.join(",", names);
        if (CONSTANTS.containsKey(key)) return CONSTANTS.get(key);

        Object value = null;
        for (String name : names) {
            try {
                value = type.getField(name).get(null);
                break;
            } catch (NoSuchFieldException e) {
                value = null;
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
        CONSTANTS.put(key, value);
        return value;
    }

    private static void spawn(Class<?> type, Object target, Location location, Visual visual,
                              double offsetX, double offsetY, double offsetZ, double speed, int count) {
        Object particle = constant(PARTICLE, visual.names);
        if (particle == null) return;

        Method spawn = method(type, "spawnParticle", PARTICLE, Location.class, int.class,
                double.class, double.class, double.class, double.class);
        invoke(spawn, target, particle, location, count, offsetX, offsetY, offsetZ, speed);
    }

    @SuppressWarnings("deprecation")
    private static byte legacyData(Block block) {
        return block.getData();
    }

    private static void setLegacy(Block block, Material type, byte data) {
        Method method = method(Block.class, "setTypeIdAndData", int.class, byte.class, boolean.class);
        Object id = call(Material.class, type, "getId");
        invoke(method, block, id, data, false);
    }

    private static void setBlockData(Block block, Object data) {
        Method method = method(Block.class, "setBlockData", findClass("org.bukkit.block.data.BlockData"), boolean.class);
        invoke(method, block, data, false);
    }

    private static Class<?> findClass(String name) {
        try {
            return Class.forName(name);
        } catch (ClassNotFoundException e) {
            return null;
        }
    }

    private static Method method(Class<?> type, String name, Class<?>... parameters) {
        try {
            return type.getMethod(name, parameters);
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Object call(Class<?> type, Object target, String name) {
        return invoke(method(type, name), target);
    }

    private static Object invoke(Method method, Object target, Object... arguments) {
        try {
            return method.invoke(target, arguments);
        } catch (IllegalAccessException | InvocationTargetException e) {
            throw new IllegalStateException(e);
        }
    }
}
