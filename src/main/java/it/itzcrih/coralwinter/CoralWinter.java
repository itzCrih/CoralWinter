package it.itzcrih.coralwinter;

import it.itzcrih.coralwinter.advent.AdventCalendar;
import it.itzcrih.coralwinter.commands.CoralWinterCommand;
import it.itzcrih.coralwinter.commands.CoralWinterTab;
import it.itzcrih.coralwinter.config.ConfigLoader;
import it.itzcrih.coralwinter.config.DataStore;
import it.itzcrih.coralwinter.listeners.OffHandListener;
import it.itzcrih.coralwinter.listeners.PlayerListener;
import it.itzcrih.coralwinter.listeners.SnowballListener;
import it.itzcrih.coralwinter.utils.Compat;
import it.itzcrih.coralwinter.utils.TemporarySnow;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.concurrent.ThreadLocalRandom;

/**
 * <a href="https://github.com/itzCrih/CoralWinter">CoralWinter</a>
 * <p>
 * A CoralMC Snowball fight plugin replica
 * made with love by
 *
 * @author itzCrih
 */

public final class CoralWinter extends JavaPlugin {
    private static final String[] BANNER = {
            "_________                     .__  __      __.__        __                ",
            "\\_   ___ \\  ________________  |  |/  \\    /  \\__| _____/  |_  ___________ ",
            "/    \\  \\/ /  _ \\_  __ \\__  \\ |  |\\   \\/\\/   /  |/    \\   __\\/ __ \\_  __ \\",
            "\\     \\___(  <_> )  | \\// __ \\|  |_\\        /|  |   |  \\  | \\  ___/|  | \\/",
            " \\______  /\\____/|__|  (____  /____/\\__/\\  / |__|___|  /__|  \\___  >__|   ",
            "        \\/                  \\/           \\/          \\/          \\/       "
    };

    private static CoralWinter instance;
    private static ConfigLoader config;

    private DataStore dataStore;
    private TemporarySnow temporarySnow;
    private PlayerListener playerListener;
    private AdventCalendar adventCalendar;

    @Override
    public void onEnable() {
        instance = this;
        if (!checkPluginYML()) return;

        config = new ConfigLoader(this);
        dataStore = new DataStore(this);
        temporarySnow = new TemporarySnow(this);
        adventCalendar = new AdventCalendar(this, dataStore);
        playerListener = new PlayerListener(this, temporarySnow, adventCalendar);

        CoralWinterCommand command = new CoralWinterCommand(this, playerListener, adventCalendar, dataStore, temporarySnow);
        PluginCommand pluginCommand = getCommand("coralwinter");
        pluginCommand.setExecutor(command);
        pluginCommand.setTabCompleter(new CoralWinterTab());

        Bukkit.getPluginManager().registerEvents(playerListener, this);
        Bukkit.getPluginManager().registerEvents(new SnowballListener(this, temporarySnow, dataStore), this);
        Bukkit.getPluginManager().registerEvents(adventCalendar, this);
        OffHandListener.register(this);

        Bukkit.getScheduler().runTaskTimer(this, this::makeItSnow, 20L, 20L);
        Bukkit.getScheduler().runTaskTimer(this, dataStore::save, 20L * 60, 20L * 60);

        for (String line : BANNER) {
            getServer().getConsoleSender().sendMessage(ChatColor.YELLOW + line);
        }
    }

    @Override
    public void onDisable() {
        if (temporarySnow != null) temporarySnow.restoreAll();
        if (adventCalendar != null) adventCalendar.closeAll();
        if (playerListener != null) playerListener.shutdown();
        if (dataStore != null) dataStore.save();
        instance = null;
    }

    public static CoralWinter getInstance() {
        return instance;
    }

    public static ConfigLoader getConfigLoader() {
        return config;
    }

    private boolean checkPluginYML() {
        if (getDescription().getAuthors().contains("itzCrih") && getDescription().getName().contains("CoralWinter")) {
            return true;
        }
        Bukkit.broadcastMessage(ChatColor.RED + "Why are you changing the plugin.yml? ( ͡° ͜ʖ ͡°)╭∩╮ weirdo");
        Bukkit.getPluginManager().disablePlugin(this);
        return false;
    }

    private void makeItSnow() {
        if (!config.getConfig().getBoolean("snow_fall.enabled")) return;

        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (Player player : Bukkit.getOnlinePlayers()) {
            Location center = player.getLocation();

            for (int i = 0; i < 50; i++) {
                double angle = random.nextDouble(Math.PI * 2);
                double distance = random.nextDouble(10);
                Location particle = center.clone().add(
                        Math.cos(angle) * distance,
                        2 + random.nextDouble(2),
                        Math.sin(angle) * distance);

                Compat.show(player, particle, Compat.Visual.SNOWFALL, 0F, -0.05F, 0F, 0.1F, 1);
            }
        }
    }
}
