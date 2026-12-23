package it.itzcrih.coralwinter.commands;

import it.itzcrih.coralwinter.CoralWinter;
import it.itzcrih.coralwinter.advent.AdventCalendar;
import it.itzcrih.coralwinter.config.ConfigLoader;
import it.itzcrih.coralwinter.config.DataStore;
import it.itzcrih.coralwinter.listeners.PlayerListener;
import it.itzcrih.coralwinter.utils.ChatUtils;
import it.itzcrih.coralwinter.utils.Compat;
import it.itzcrih.coralwinter.utils.SantaShovel;
import it.itzcrih.coralwinter.utils.TemporarySnow;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * <a href="https://github.com/itzCrih/CoralWinter">CoralWinter</a>
 * This code is made by
 * @author itzCrih
 */

public class CoralWinterCommand implements CommandExecutor {

    private static final int ADD_SNOW_RADIUS = 50;
    private static final int ADD_SNOW_COLUMNS_PER_TICK = 500;

    private final JavaPlugin plugin;
    private final PlayerListener playerListener;
    private final AdventCalendar adventCalendar;
    private final DataStore dataStore;
    private final TemporarySnow temporarySnow;
    private final Map<UUID, Long> snowfallCooldowns = new HashMap<>();
    private boolean addingSnow;

    public CoralWinterCommand(JavaPlugin plugin, PlayerListener playerListener, AdventCalendar adventCalendar,
                              DataStore dataStore, TemporarySnow temporarySnow) {
        this.plugin = plugin;
        this.playerListener = playerListener;
        this.adventCalendar = adventCalendar;
        this.dataStore = dataStore;
        this.temporarySnow = temporarySnow;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length == 0) {
            if (sender.hasPermission("coralwinter.command.help")) {
                sendHelpMessages(sender);
            } else {
                sender.sendMessage(ChatUtils.colorize("&7Running &bCoralWinter &7v"
                        + plugin.getDescription().getVersion() + " &7developed by &bitzCrih&7."));
                sender.sendMessage(ChatUtils.colorize("&n&b https://github.com/itzCrih/CoralWinter"));
            }
            return true;
        }

        String subCommand = args[0].toLowerCase();
        switch (subCommand) {
            case "reload":
                if (allowed(sender, "reload")) handleReload(sender);
                return true;

            case "version":
                if (allowed(sender, "version")) handleVersion(sender);
                return true;

            case "top":
                if (allowed(sender, "top")) handleTop(sender);
                return true;

            case "santashovel":
            case "snow":
            case "addsnow":
            case "advent":
            case "stats":
                break;

            default:
                sender.sendMessage(message("errors.unknown_subcommand"));
                return true;
        }

        if (!(sender instanceof Player)) {
            sender.sendMessage(message("errors.players_only"));
            return true;
        }
        Player player = (Player) sender;

        switch (subCommand) {
            case "santashovel":
                handleSantaShovel(player);
                break;
            case "snow":
                if (allowed(player, "snow")) handleSnowfall(player, args);
                break;
            case "addsnow":
                if (allowed(player, "addsnow")) handleAddSnow(player);
                break;
            case "advent":
                if (allowed(player, "advent")) adventCalendar.open(player);
                break;
            default:
                if (allowed(player, "top")) handleStats(player);
                break;
        }
        return true;
    }

    private boolean allowed(CommandSender sender, String subCommand) {
        if (sender.hasPermission("coralwinter.command." + subCommand)) return true;
        sender.sendMessage(message("errors.no_perm"));
        return false;
    }

    private void handleVersion(CommandSender sender) {
        sender.sendMessage(ChatUtils.colorize(
                "&b&l=== CoralWinter Diagnostics ===\n" +
                        "&7Plugin version: &f" + plugin.getDescription().getVersion() + "\n" +
                        "&7Server version: &f" + Bukkit.getVersion() + "\n" +
                        "&7Online players: &f" + Bukkit.getOnlinePlayers().size() + "\n" +
                        "&7Snowfall cooldown tracked: &f" + snowfallCooldowns.size()
        ));
    }

    private void handleReload(CommandSender sender) {
        ConfigLoader config = CoralWinter.getConfigLoader();
        config.reload();

        for (Player online : Bukkit.getOnlinePlayers()) {
            playerListener.refreshShovelEffects(online);
        }
        if (sender instanceof Player) {
            Player player = (Player) sender;
            Compat.play(player, Compat.Audio.LEVEL_UP, 1.0f);
        }
        sender.sendMessage(message("commands.reloaded_successfully"));
    }

    private void handleSantaShovel(Player player) {
        if (!CoralWinter.getConfigLoader().getConfig().getBoolean("santashovel.enable_command")) {
            player.sendMessage(message("errors.command_disabled"));
            return;
        }
        if (!allowed(player, "santashovel")) return;

        if (!SantaShovel.give(player)) {
            player.sendMessage(message("errors.inventory_full"));
            return;
        }
        playerListener.refreshShovelEffects(player);
        player.sendMessage(message("commands.shovel_received"));
    }

    private void handleStats(Player player) {
        player.sendMessage(message("commands.stats")
                .replace("%hits%", String.valueOf(dataStore.getHits(player.getUniqueId())))
                .replace("%taken%", String.valueOf(dataStore.getTaken(player.getUniqueId()))));
    }

    private void handleTop(CommandSender sender) {
        List<DataStore.Score> scores = dataStore.getTopHitters(10);
        if (scores.isEmpty()) {
            sender.sendMessage(message("commands.top_empty"));
            return;
        }

        sender.sendMessage(message("commands.top_header"));
        for (int i = 0; i < scores.size(); i++) {
            sender.sendMessage(message("commands.top_entry")
                    .replace("%position%", String.valueOf(i + 1))
                    .replace("%player%", scores.get(i).getName())
                    .replace("%hits%", String.valueOf(scores.get(i).getHits())));
        }
    }

    private void handleAddSnow(Player player) {
        if (addingSnow) {
            player.sendMessage(message("errors.already_adding_snow"));
            return;
        }
        addingSnow = true;
        player.sendMessage(message("commands.adding_snow"));

        Location center = player.getLocation();
        World world = center.getWorld();
        int side = ADD_SNOW_RADIUS * 2 + 1;

        new BukkitRunnable() {
            private int index;

            @Override
            public void run() {
                for (int i = 0; i < ADD_SNOW_COLUMNS_PER_TICK && index < side * side; i++, index++) {
                    int x = center.getBlockX() + index / side - ADD_SNOW_RADIUS;
                    int z = center.getBlockZ() + index % side - ADD_SNOW_RADIUS;
                    addLayer(world, x, z);
                }

                if (index >= side * side) {
                    cancel();
                    addingSnow = false;
                    player.sendMessage(message("commands.successfully_added_snow"));
                }
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    private void addLayer(World world, int x, int z) {
        int y = world.getHighestBlockYAt(x, z);
        if (y <= Compat.minHeight(world) || y >= world.getMaxHeight() - 1) return;

        Block block = world.getBlockAt(x, y, z);
        if (block.getType() != Material.AIR) {
            block = block.getRelative(BlockFace.UP);
        }
        if (block.getType() == Material.AIR
                && block.getRelative(BlockFace.DOWN).getType().isOccluding()
                && !temporarySnow.isTracked(block)) {
            block.setType(Material.SNOW);
        }
    }

    private void handleSnowfall(Player player, String[] args) {
        Player target = player;

        if (args.length > 1) {
            target = Bukkit.getPlayer(args[1]);
            if (target == null) {
                player.sendMessage(message("errors.player_not_found").replace("%target%", args[1]));
                return;
            }
        }

        UUID uuid = player.getUniqueId();
        long now = System.currentTimeMillis();
        long readyAt = snowfallCooldowns.getOrDefault(uuid, 0L);
        if (now < readyAt) {
            player.sendMessage(message("commands.cooldown")
                    .replace("%time_remaining%", String.valueOf((readyAt - now + 999) / 1000)));
            return;
        }

        snowfallCooldowns.put(uuid, now
                + CoralWinter.getConfigLoader().getConfig().getInt("snow_command.cooldown") * 1000L);
        player.sendMessage(message("commands.snow_start").replace("%target%", target.getName()));
        startSnowfallEffect(target);
    }

    private void startSnowfallEffect(Player target) {
        int duration = CoralWinter.getConfigLoader().getConfig().getInt("snow_command.seconds");

        new BukkitRunnable() {
            private int ticksLeft = duration * 20;

            @Override
            public void run() {
                if (!target.isOnline()) {
                    cancel();
                    return;
                }
                if (ticksLeft <= 0) {
                    target.sendMessage(message("commands.snow_end").replace("%target%", target.getName()));
                    cancel();
                    return;
                }

                Location above = target.getLocation().add(0, 1, 0);
                Compat.show(above, Compat.Visual.SNOWFALL, 0.6F, 0.6F, 0.6F, 0.05F, 20);
                Compat.show(above, Compat.Visual.SNOW_BURST, 0.4F, 0.4F, 0.4F, 0.1F, 10);
                ticksLeft -= 10;
            }
        }.runTaskTimer(plugin, 0L, 10L);
    }

    private String message(String path) {
        return CoralWinter.getConfigLoader().getMessage(path);
    }

    private void sendHelpMessages(CommandSender sender) {
        sender.sendMessage(ChatUtils.colorize(
                "&b&l====[ Coral&f&lWinter &7v" + plugin.getDescription().getVersion() + " ]====\n" +
                        "&3/coralwinter reload &7- Reload configs\n" +
                        "&3/coralwinter santashovel &7- Get shovel\n" +
                        "&3/coralwinter snow <player> &7- Snow particles\n" +
                        "&3/coralwinter addsnow &7- Add snow in the lobby\n" +
                        "&3/coralwinter advent &7- Advent calendar\n" +
                        "&3/coralwinter stats &7- Your snowball stats\n" +
                        "&3/coralwinter top &7- Best snowball throwers\n" +
                        "&3/coralwinter version &7- Plugin diagnostics\n" +
                        "&b&l==============================="
        ));
    }
}
