package it.itzcrih.coralwinter.listeners;

import it.itzcrih.coralwinter.CoralWinter;
import it.itzcrih.coralwinter.advent.AdventCalendar;
import it.itzcrih.coralwinter.config.DataStore;
import it.itzcrih.coralwinter.utils.Compat;
import it.itzcrih.coralwinter.utils.SantaShovel;
import it.itzcrih.coralwinter.utils.TemporarySnow;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.entity.Snowball;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

/**
 * <a href="https://github.com/itzCrih/CoralWinter">CoralWinter</a>
 * This code is made by
 * @author itzCrih
 */

public class SnowballListener implements Listener {

    private final JavaPlugin plugin;
    private final TemporarySnow temporarySnow;
    private final DataStore dataStore;

    public SnowballListener(JavaPlugin plugin, TemporarySnow temporarySnow, DataStore dataStore) {
        this.plugin = plugin;
        this.temporarySnow = temporarySnow;
        this.dataStore = dataStore;
    }

    @EventHandler(ignoreCancelled = true)
    public void onLaunch(ProjectileLaunchEvent event) {
        if (!config().getBoolean("snowball.trail")) return;
        if (!(event.getEntity() instanceof Snowball) || !(event.getEntity().getShooter() instanceof Player)) return;

        Snowball snowball = (Snowball) event.getEntity();
        new BukkitRunnable() {
            private int ticks;

            @Override
            public void run() {
                if (!snowball.isValid() || ++ticks > 100) {
                    cancel();
                    return;
                }
                Compat.show(snowball.getLocation(), Compat.Visual.SNOW_BURST, 0F, 0F, 0F, 0F, 2);
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    @EventHandler
    public void onHit(ProjectileHitEvent event) {
        if (!(event.getEntity() instanceof Snowball) || !(event.getEntity().getShooter() instanceof Player)) return;

        temporarySnow.impact(findImpact((Snowball) event.getEntity()));
    }

    private Location findImpact(Snowball snowball) {
        Location current = snowball.getLocation();
        Vector velocity = snowball.getVelocity();
        double length = velocity.length();
        if (length == 0) return current;

        Vector step = velocity.clone().multiply(0.25 / length);
        for (double travelled = 0; travelled < length; travelled += 0.25) {
            Location next = current.clone().add(step);
            if (next.getBlock().getType().isSolid()) break;
            current = next;
        }
        return current;
    }

    @EventHandler
    public void onPlayerDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player)) return;

        if (event.getDamager() instanceof Player || event.getDamager().hasMetadata(PlayerListener.ABILITY_ARROW)
                || event.getDamager() instanceof Firework && event.getDamager().hasMetadata(AdventCalendar.REWARD_FIREWORK)) {
            event.setCancelled(true);
            return;
        }

        if (!(event.getDamager() instanceof Snowball)) return;

        Snowball snowball = (Snowball) event.getDamager();
        if (!(snowball.getShooter() instanceof Player)) return;

        Player damaged = (Player) event.getEntity();
        Player damager = (Player) snowball.getShooter();

        Material held = damaged.getInventory().getItemInHand().getType();
        if (held != Compat.snowball() && held != SantaShovel.getType()) {
            event.setCancelled(true);
            return;
        }

        dataStore.addHit(damager, damaged);

        Compat.play(damager, Compat.Audio.DIG_SNOW, 2.0f);
        Compat.play(damager, Compat.Audio.ARROW_HIT, 1.3f);
        Compat.play(damaged.getLocation(), Compat.Audio.STEP_SNOW, 1.0f, 1.3f);
        Compat.show(damaged.getLocation(), Compat.Visual.SNOW_BURST, 0.2F, 0.5F, 0.2F, 0.2F, 12);
        Compat.show(damaged.getLocation(), Compat.Visual.FLAME, 0.2F, 0.5F, 0.2F, 0.2F, 12);

        if (config().getBoolean("snowball.snowball_knockback.enabled")) {
            Vector knockback = damager.getLocation().getDirection()
                    .multiply(config().getDouble("snowball.snowball_knockback.horizontal"));
            knockback.setY(knockback.getY() + config().getDouble("snowball.snowball_knockback.vertical"));
            damaged.setVelocity(knockback);
        }
    }

    private FileConfiguration config() {
        return CoralWinter.getConfigLoader().getConfig();
    }
}
