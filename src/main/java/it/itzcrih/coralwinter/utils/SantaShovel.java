package it.itzcrih.coralwinter.utils;

import it.itzcrih.coralwinter.CoralWinter;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/**
 * <a href="https://github.com/itzCrih/CoralWinter">CoralWinter</a>
 * This code is made by
 * @author itzCrih
 */

public class SantaShovel {
    private static final String MARKER_ID = "coralwinter_santa_shovel";
    private static final String HIDDEN_MARKER = "\u200B" + ChatColor.BLACK + MARKER_ID;

    private SantaShovel() {
    }

    public static boolean give(Player player) {
        if (has(player)) return true;
        return player.getInventory().addItem(create()).isEmpty();
    }

    public static boolean has(Player player) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (isSantaShovel(item)) return true;
        }
        return false;
    }

    public static boolean isSantaShovel(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;

        ItemMeta meta = item.getItemMeta();
        return meta.hasLore() && meta.getLore().stream().anyMatch(line -> ChatColor.stripColor(line).contains(MARKER_ID));
    }

    public static Material getType() {
        String name = CoralWinter.getConfigLoader().getConfig().getString("santashovel.type");
        Material type = Compat.material(name);
        return type != null ? type : Compat.material("DIAMOND_SHOVEL");
    }

    private static ItemStack create() {
        ItemStack shovel = new ItemStack(getType(), 1);
        ItemMeta meta = shovel.getItemMeta();

        String displayName = CoralWinter.getConfigLoader().getConfig().getString("santashovel.display_name");
        meta.setDisplayName(ChatUtils.colorize(displayName));

        List<String> lore = new ArrayList<>(ChatUtils.colorize(
                CoralWinter.getConfigLoader().getConfig().getStringList("santashovel.lore")));
        lore.add(HIDDEN_MARKER);
        meta.setLore(lore);

        if (CoralWinter.getConfigLoader().getConfig().getBoolean("santashovel.enable_glow")) {
            Compat.addGlow(meta, 3);
        }

        Compat.setUnbreakable(meta);
        shovel.setItemMeta(meta);
        return shovel;
    }
}
