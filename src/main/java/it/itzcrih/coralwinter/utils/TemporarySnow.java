package it.itzcrih.coralwinter.utils;

import it.itzcrih.coralwinter.CoralWinter;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/**
 * <a href="https://github.com/itzCrih/CoralWinter">CoralWinter</a>
 * This code is made by
 * @author itzCrih
 */

public class TemporarySnow {

    private static final int MAX_LAYERS = 8;

    private final JavaPlugin plugin;
    private final Map<Location, Change> changes = new HashMap<>();

    public TemporarySnow(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void impact(Location location) {
        FileConfiguration config = CoralWinter.getConfigLoader().getConfig();
        if (!config.getBoolean("snowball.impact_snow.enabled")) return;

        int radius = Math.max(0, Math.min(5, config.getInt("snowball.impact_snow.radius")));
        long ticks = Math.max(1, config.getInt("snowball.impact_snow.seconds")) * 20L;
        pileUp(location, radius, ticks);
    }

    public void pileUp(Location impact, int radius, long ticks) {
        World world = impact.getWorld();
        int centerX = impact.getBlockX();
        int centerY = impact.getBlockY();
        int centerZ = impact.getBlockZ();

        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                int distance = x * x + z * z;
                if (distance > radius * radius + 1) continue;

                Block block = findSurface(world, centerX + x, centerY, centerZ + z);
                if (block == null) continue;

                int layers = Compat.snowLayers(block);
                if (layers == 0) {
                    int added = distance == 0 ? 2 : 1;
                    change(block, ticks);
                    Compat.setSnow(block, added);
                } else if (layers < MAX_LAYERS) {
                    int added = distance <= 1 ? 2 : 1;
                    change(block, ticks);
                    Compat.setSnow(block, Math.min(MAX_LAYERS, layers + added));
                }
            }
        }
    }

    public void removeFor(Block block, long ticks) {
        change(block, ticks);
        block.setType(Material.AIR, false);
    }

    public boolean isTracked(Block block) {
        return changes.containsKey(block.getLocation());
    }

    public void restoreAll() {
        for (Location location : new ArrayList<>(changes.keySet())) {
            restore(location);
        }
    }

    private Block findSurface(World world, int x, int y, int z) {
        for (int offset = 1; offset >= -4; offset--) {
            int currentY = y + offset;
            if (currentY <= Compat.minHeight(world) || currentY >= world.getMaxHeight()) continue;

            Block block = world.getBlockAt(x, currentY, z);
            if (block.getType() != Material.AIR && block.getType() != Material.SNOW) continue;

            Material below = block.getRelative(BlockFace.DOWN).getType();
            if (below.isOccluding() || below == Material.SNOW_BLOCK) return block;
        }
        return null;
    }

    private void change(Block block, long ticks) {
        Location location = block.getLocation();
        Change change = changes.get(location);
        if (change == null) {
            change = new Change(Compat.capture(block));
            changes.put(location, change);
        } else {
            change.task.cancel();
        }

        change.task = Bukkit.getScheduler().runTaskLater(plugin, () -> restore(location), ticks);
    }

    private void restore(Location location) {
        Change change = changes.remove(location);
        if (change == null) return;
        change.task.cancel();

        Block block = location.getBlock();
        if (block.getType() == Material.AIR || block.getType() == Material.SNOW) {
            Compat.restore(block, change.snapshot);
        }
    }

    private static class Change {
        private final Object snapshot;
        private BukkitTask task;

        private Change(Object snapshot) {
            this.snapshot = snapshot;
        }
    }
}
