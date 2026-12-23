package it.itzcrih.coralwinter.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * <a href="https://github.com/itzCrih/CoralWinter">CoralWinter</a>
 * This code is made by
 * @author itzCrih
 */

public class DataStore {

    private final JavaPlugin plugin;
    private final File file;
    private final YamlConfiguration data;
    private boolean dirty;

    public DataStore(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "data.yml");
        this.data = YamlConfiguration.loadConfiguration(file);
    }

    public boolean hasClaimed(UUID uuid, int year, int day) {
        return data.getIntegerList(adventPath(uuid, year)).contains(day);
    }

    public void setClaimed(UUID uuid, int year, int day) {
        List<Integer> days = data.getIntegerList(adventPath(uuid, year));
        days.add(day);
        data.set(adventPath(uuid, year), days);
        dirty = true;
        save();
    }

    public void addHit(Player shooter, Player target) {
        increment(shooter, "hits");
        increment(target, "taken");
    }

    public int getHits(UUID uuid) {
        return data.getInt("stats." + uuid + ".hits");
    }

    public int getTaken(UUID uuid) {
        return data.getInt("stats." + uuid + ".taken");
    }

    public List<Score> getTopHitters(int limit) {
        List<Score> scores = new ArrayList<>();
        ConfigurationSection stats = data.getConfigurationSection("stats");
        if (stats == null) return scores;

        for (String uuid : stats.getKeys(false)) {
            int hits = stats.getInt(uuid + ".hits");
            if (hits > 0) {
                scores.add(new Score(stats.getString(uuid + ".name", "?"), hits));
            }
        }
        scores.sort((a, b) -> Integer.compare(b.hits, a.hits));
        return scores.subList(0, Math.min(limit, scores.size()));
    }

    public void save() {
        if (!dirty) return;
        try {
            data.save(file);
            dirty = false;
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save data.yml: " + e.getMessage());
        }
    }

    private void increment(Player player, String key) {
        String path = "stats." + player.getUniqueId();
        data.set(path + ".name", player.getName());
        data.set(path + "." + key, data.getInt(path + "." + key) + 1);
        dirty = true;
    }

    private String adventPath(UUID uuid, int year) {
        return "advent." + year + "." + uuid;
    }

    public static class Score {
        private final String name;
        private final int hits;

        private Score(String name, int hits) {
            this.name = name;
            this.hits = hits;
        }

        public String getName() {
            return name;
        }

        public int getHits() {
            return hits;
        }
    }
}
