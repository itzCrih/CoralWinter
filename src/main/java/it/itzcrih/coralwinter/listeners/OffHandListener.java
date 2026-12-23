package it.itzcrih.coralwinter.listeners;

import it.itzcrih.coralwinter.utils.SantaShovel;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * <a href="https://github.com/itzCrih/CoralWinter">CoralWinter</a>
 * This code is made by
 * @author itzCrih
 */

public class OffHandListener implements Listener {

    public static void register(JavaPlugin plugin) {
        Class<? extends Event> swapEvent;
        try {
            swapEvent = Class.forName("org.bukkit.event.player.PlayerSwapHandItemsEvent").asSubclass(Event.class);
        } catch (ClassNotFoundException e) {
            return;
        }

        Bukkit.getPluginManager().registerEvent(swapEvent, new OffHandListener(), EventPriority.NORMAL,
                (listener, event) -> onSwap(event), plugin);
    }

    private static void onSwap(Event event) {
        if (((PlayerEvent) event).getPlayer().getGameMode() == GameMode.CREATIVE) return;
        if (holdsShovel(event, "getMainHandItem") || holdsShovel(event, "getOffHandItem")) {
            ((Cancellable) event).setCancelled(true);
        }
    }

    private static boolean holdsShovel(Event event, String getter) {
        try {
            return SantaShovel.isSantaShovel((ItemStack) event.getClass().getMethod(getter).invoke(event));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
