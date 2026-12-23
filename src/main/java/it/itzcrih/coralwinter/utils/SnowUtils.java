package it.itzcrih.coralwinter.utils;

import it.itzcrih.coralwinter.CoralWinter;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

/**
 * <a href="https://github.com/itzCrih/CoralWinter">CoralWinter</a>
 * This code is made by
 * @author itzCrih
 */

public class SnowUtils {

    public static boolean canBreakSnowBlock(Player player, Block block) {
        return player.getInventory().getItemInHand().getType() == SantaShovel.getType()
                && (block.getType() == Material.SNOW_BLOCK || block.getType() == Material.SNOW);
    }

    public static void giveSnowball(Player player) {
        FileConfiguration config = CoralWinter.getConfigLoader().getConfig();

        if (config.getBoolean("snowball.enable_limit")) {
            int totalSnowballs = 0;
            for (ItemStack item : player.getInventory().getContents()) {
                if (item != null && item.getType() == Compat.snowball()) {
                    totalSnowballs += item.getAmount();
                }
            }

            if (totalSnowballs >= config.getInt("snowball.max_limit")) {
                player.sendMessage(CoralWinter.getConfigLoader().getMessage("errors.maximum_amount"));
                return;
            }
        }

        Compat.play(player, Compat.Audio.DIG_SNOW, 1.0f);
        playBreakSound(player, config.getString("santashovel.sound_when_breaking"));
        Compat.show(player.getLocation(), Compat.Visual.SNOW_BURST, 0.2F, 0.5F, 0.2F, 0.2F, 12);

        ItemStack snowball = new ItemStack(Compat.snowball(), 1);
        ItemMeta meta = snowball.getItemMeta();
        meta.setDisplayName(ChatUtils.colorize(config.getString("snowball.display_name")));

        List<String> lore = config.getStringList("snowball.lore");
        if (!lore.isEmpty()) {
            meta.setLore(ChatUtils.colorize(lore));
        }
        if (config.getBoolean("snowball.enable_glow")) {
            Compat.addGlow(meta, 1);
        }

        snowball.setItemMeta(meta);
        player.getInventory().addItem(snowball);
    }

    private static void playBreakSound(Player player, String name) {
        if (!Compat.play(player, name, 2.0f)) {
            CoralWinter.getInstance().getLogger().warning("Invalid sound in santashovel.sound_when_breaking: " + name);
        }
    }
}
