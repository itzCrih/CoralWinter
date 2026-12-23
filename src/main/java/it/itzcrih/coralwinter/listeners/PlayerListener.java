package it.itzcrih.coralwinter.listeners;

import it.itzcrih.coralwinter.CoralWinter;
import it.itzcrih.coralwinter.advent.AdventCalendar;
import it.itzcrih.coralwinter.utils.ChatUtils;
import it.itzcrih.coralwinter.utils.Compat;
import it.itzcrih.coralwinter.utils.SantaShovel;
import it.itzcrih.coralwinter.utils.SnowUtils;
import it.itzcrih.coralwinter.utils.TemporarySnow;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * <a href="https://github.com/itzCrih/CoralWinter">CoralWinter</a>
 * This code is made by
 * @author itzCrih
 */

public class PlayerListener implements Listener {

    static final String ABILITY_ARROW = "coralwinter_ability";

    private final JavaPlugin plugin;
    private final TemporarySnow temporarySnow;
    private final AdventCalendar adventCalendar;
    private final Map<UUID, Long> cooldowns = new HashMap<>();
    private final Map<UUID, Boolean> empowered = new HashMap<>();

    public PlayerListener(JavaPlugin plugin, TemporarySnow temporarySnow, AdventCalendar adventCalendar) {
        this.plugin = plugin;
        this.temporarySnow = temporarySnow;
        this.adventCalendar = adventCalendar;
    }

    public void refreshShovelEffects(Player player) {
        boolean holding = config().getBoolean("santashovel.when_holding_enable_effects")
                && SantaShovel.isSantaShovel(player.getInventory().getItemInHand());
        setShovelEffects(player, holding);
    }

    public void shutdown() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            setShovelEffects(player, false);
        }
    }

    private void setShovelEffects(Player player, boolean enabled) {
        UUID uuid = player.getUniqueId();

        if (enabled) {
            if (empowered.containsKey(uuid)) return;
            empowered.put(uuid, player.getAllowFlight());
            player.removePotionEffect(PotionEffectType.SPEED);
            player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, 2, false, false));
            player.setAllowFlight(true);
            Compat.play(player, Compat.Audio.LEVEL_UP, 1.0f);
            return;
        }

        Boolean couldFly = empowered.remove(uuid);
        if (couldFly == null) return;

        player.removePotionEffect(PotionEffectType.SPEED);
        GameMode mode = player.getGameMode();
        if (!couldFly && (mode == GameMode.SURVIVAL || mode == GameMode.ADVENTURE)) {
            player.setFlying(false);
            player.setAllowFlight(false);
        }
    }

    private void refreshLater(Player player) {
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) refreshShovelEffects(player);
        });
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        if (event.getPlayer().getGameMode() == GameMode.CREATIVE) return;
        if (config().getBoolean("world_protection.disable_player_drop")
                || config().getBoolean("santashovel.disable_drop")
                && SantaShovel.isSantaShovel(event.getItemDrop().getItemStack())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPickup(PlayerPickupItemEvent event) {
        if (event.getPlayer().getGameMode() == GameMode.CREATIVE) return;
        if (config().getBoolean("world_protection.disable_player_pickup")
                || config().getBoolean("santashovel.disable_pickup")
                && SantaShovel.isSantaShovel(event.getItem().getItemStack())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        HumanEntity clicker = event.getWhoClicked();
        if (clicker.getGameMode() == GameMode.CREATIVE) return;

        int hotbar = event.getHotbarButton();
        if (SantaShovel.isSantaShovel(event.getCurrentItem())
                || SantaShovel.isSantaShovel(event.getCursor())
                || hotbar >= 0 && SantaShovel.isSantaShovel(clicker.getInventory().getItem(hotbar))) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getWhoClicked().getGameMode() == GameMode.CREATIVE) return;
        if (SantaShovel.isSantaShovel(event.getOldCursor())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player) {
            refreshLater((Player) event.getPlayer());
        }
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        if (config().getBoolean("santashovel.give_on_join")) {
            SantaShovel.give(player);
        }
        refreshLater(player);
        adventCalendar.greet(player);

        // Questo codice invierà solo a me un messaggio in chat per informarmi che state usando il mio plugin. Per favore non rimuoverlo.
        if (player.getName().equals("itz_Crih") || player.getName().equals("TeoChillato")) {
            player.sendMessage(ChatUtils.colorize(
                    "&b&l====[ CoralWinter Notice ]====\n" +
                            "&7Questo server sta usando &bCoralWinter&7!\n" +
                            "\n" +
                            "&3" + plugin.getDescription().getName() +
                            " &7&o v" + plugin.getDescription().getVersion() + "\n" +
                            "&7Autore: &3" + plugin.getDescription().getAuthors() + "\n" +
                            "&b&l==============================="
            ));
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        setShovelEffects(event.getPlayer(), false);
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        event.getDrops().removeIf(SantaShovel::isSantaShovel);
        setShovelEffects(event.getEntity(), false);
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!player.isOnline()) return;
            if (config().getBoolean("santashovel.give_on_join")) {
                SantaShovel.give(player);
            }
            refreshShovelEffects(player);
        });
    }

    @EventHandler
    public void onBlockPlace(BlockPlaceEvent event) {
        if (!config().getBoolean("world_protection.disable_block_placement")) return;

        if (event.getPlayer().getGameMode() != GameMode.CREATIVE) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        Block block = event.getBlock();

        if (SnowUtils.canBreakSnowBlock(player, block)) {
            event.setCancelled(true);
            SnowUtils.giveSnowball(player);
            temporarySnow.removeFor(block, config().getInt("snow_respawn_seconds") * 20L);
            return;
        }

        if (config().getBoolean("world_protection.disable_block_breaking")
                && player.getGameMode() != GameMode.CREATIVE) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onItemHeld(PlayerItemHeldEvent event) {
        refreshLater(event.getPlayer());
    }

    @EventHandler
    public void onRightClick(PlayerInteractEvent event) {
        if (!config().getBoolean("santashovel.right_click_ability_enabled")) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        if (!Compat.isMainHand(event) || !SantaShovel.isSantaShovel(player.getInventory().getItemInHand())) return;
        event.setCancelled(true);

        UUID uuid = player.getUniqueId();
        long now = System.currentTimeMillis();
        long readyAt = cooldowns.getOrDefault(uuid, 0L);
        if (now < readyAt) {
            player.sendMessage(CoralWinter.getConfigLoader().getMessage("errors.ability_cooldown")
                    .replace("%time_remaining%", String.valueOf((readyAt - now + 999) / 1000)));
            return;
        }
        cooldowns.put(uuid, now + config().getInt("santashovel.ability_cooldown") * 1000L);

        Arrow arrow = player.launchProjectile(Arrow.class);
        arrow.setVelocity(player.getLocation().getDirection().multiply(2));
        arrow.setMetadata(ABILITY_ARROW, new FixedMetadataValue(plugin, true));
        Compat.play(player, Compat.Audio.SHOOT_ARROW, 1.0f);

        Bukkit.getScheduler().runTaskLater(plugin, () -> explode(player, arrow), 30L);
    }

    private void explode(Player shooter, Arrow arrow) {
        Location center = arrow.getLocation();
        arrow.remove();

        temporarySnow.impact(center);

        Compat.show(center, Compat.Visual.EXPLOSION, 0F, 0F, 0F, 0F, 1);
        Compat.play(center, Compat.Audio.EXPLODE, 2.0f, 1.0f);

        for (Player nearby : center.getWorld().getPlayers()) {
            if (nearby.equals(shooter) || nearby.getLocation().distanceSquared(center) > 25) continue;

            Vector direction = nearby.getLocation().toVector().subtract(center.toVector());
            if (direction.lengthSquared() > 1.0E-4) {
                direction.normalize().multiply(3.0);
            }
            nearby.setVelocity(direction.setY(1.5));
        }
    }

    private FileConfiguration config() {
        return CoralWinter.getConfigLoader().getConfig();
    }
}
