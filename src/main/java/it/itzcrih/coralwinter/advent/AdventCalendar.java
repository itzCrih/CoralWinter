package it.itzcrih.coralwinter.advent;

import it.itzcrih.coralwinter.CoralWinter;
import it.itzcrih.coralwinter.config.DataStore;
import it.itzcrih.coralwinter.utils.Compat;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.plugin.java.JavaPlugin;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.Month;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * <a href="https://github.com/itzCrih/CoralWinter">CoralWinter</a>
 * This code is made by
 * @author itzCrih
 */

public class AdventCalendar implements Listener {

    public static final String REWARD_FIREWORK = "coralwinter_reward";

    private static final int DAYS = 25;
    private static final int SIZE = 36;
    private static final int INFO_SLOT = 34;

    private final JavaPlugin plugin;
    private final DataStore dataStore;
    private final Set<Player> viewers = new HashSet<>();

    public AdventCalendar(JavaPlugin plugin, DataStore dataStore) {
        this.plugin = plugin;
        this.dataStore = dataStore;
    }

    public void open(Player player) {
        if (!config().getBoolean("advent_calendar.enabled")) {
            player.sendMessage(message("errors.command_disabled"));
            return;
        }

        CalendarHolder holder = new CalendarHolder();
        holder.inventory = Bukkit.createInventory(holder, SIZE, message("advent.title"));
        render(player, holder.inventory);
        player.openInventory(holder.inventory);
        viewers.add(player);
        Compat.play(player, Compat.Audio.CHEST_OPEN, 1.0f);
    }

    public void greet(Player player) {
        LocalDate today = today();
        if (today.getMonth() != Month.DECEMBER) return;

        if (config().getBoolean("holiday.join_title") && today.getDayOfMonth() <= DAYS) {
            int left = DAYS - today.getDayOfMonth();
            player.sendTitle(
                    message("holiday.title"),
                    message(left == 0 ? "holiday.today" : "holiday.countdown").replace("%days%", String.valueOf(left)));
        }

        if (config().getBoolean("advent_calendar.enabled")
                && config().getBoolean("advent_calendar.join_reminder")
                && player.hasPermission("coralwinter.command.advent")
                && today.getDayOfMonth() <= DAYS
                && !dataStore.hasClaimed(player.getUniqueId(), today.getYear(), today.getDayOfMonth())) {
            player.sendMessage(message("advent.reminder"));
        }
    }

    public void closeAll() {
        for (Player player : new ArrayList<>(viewers)) {
            player.closeInventory();
        }
        viewers.clear();
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getInventory().getHolder() instanceof CalendarHolder) {
            viewers.remove(event.getPlayer());
        }
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof CalendarHolder)) return;
        event.setCancelled(true);

        int day = dayAt(event.getRawSlot());
        if (day == 0 || !(event.getWhoClicked() instanceof Player)) return;

        claim((Player) event.getWhoClicked(), event.getInventory(), day);
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof CalendarHolder) {
            event.setCancelled(true);
        }
    }

    private void claim(Player player, Inventory inventory, int day) {
        LocalDate today = today();
        State state = stateOf(player, today, day);

        if (state != State.AVAILABLE) {
            player.sendMessage(message("advent." + state.key));
            Compat.play(player, Compat.Audio.NOTE_BASS, 1.0f);
            return;
        }

        List<ItemStack> items = rewardItems(day);
        int freeSlots = 0;
        for (ItemStack content : Compat.storageContents(player)) {
            if (content == null) freeSlots++;
        }
        if (freeSlots < items.size()) {
            player.sendMessage(message("advent.inventory_full"));
            return;
        }

        dataStore.setClaimed(player.getUniqueId(), today.getYear(), day);
        for (ItemStack item : items) {
            player.getInventory().addItem(item);
        }
        for (String command : config().getStringList(rewardPath(day, "commands"))) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command.replace("%player%", player.getName()));
        }

        player.sendMessage(message("advent.opened").replace("%day%", String.valueOf(day)));
        Compat.play(player, Compat.Audio.LEVEL_UP, 1.5f);
        launchFirework(player);
        render(player, inventory);
    }

    private void render(Player player, Inventory inventory) {
        LocalDate today = today();

        for (int day = 1; day <= DAYS; day++) {
            State state = stateOf(player, today, day);
            ItemStack item = state.icon(day);
            ItemMeta meta = item.getItemMeta();
            meta.setDisplayName(message("advent.day_name").replace("%day%", String.valueOf(day)));

            List<String> lore = new ArrayList<>();
            lore.add(message("advent." + state.key));
            meta.setLore(lore);

            if (state == State.AVAILABLE && day == today.getDayOfMonth()) {
                Compat.addGlow(meta, 1);
                meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            }
            item.setItemMeta(meta);
            inventory.setItem(slotOf(day), item);
        }

        ItemStack info = new ItemStack(Compat.snowball());
        ItemMeta meta = info.getItemMeta();
        meta.setDisplayName(message("advent.info_name"));
        List<String> lore = new ArrayList<>();
        lore.add(message("commands.stats")
                .replace("%hits%", String.valueOf(dataStore.getHits(player.getUniqueId())))
                .replace("%taken%", String.valueOf(dataStore.getTaken(player.getUniqueId()))));
        meta.setLore(lore);
        info.setItemMeta(meta);
        inventory.setItem(INFO_SLOT, info);
    }

    private State stateOf(Player player, LocalDate today, int day) {
        if (today.getMonth() != Month.DECEMBER) return State.LOCKED;
        if (dataStore.hasClaimed(player.getUniqueId(), today.getYear(), day)) return State.CLAIMED;
        if (day > today.getDayOfMonth()) return State.LOCKED;
        if (day < today.getDayOfMonth() && !config().getBoolean("advent_calendar.catch_up")) return State.MISSED;
        return State.AVAILABLE;
    }

    private List<ItemStack> rewardItems(int day) {
        List<ItemStack> items = new ArrayList<>();
        for (String entry : config().getStringList(rewardPath(day, "items"))) {
            String[] parts = entry.split(":");
            Material material = Compat.material(parts[0]);
            int amount = 1;
            try {
                if (parts.length > 1) amount = Integer.parseInt(parts[1].trim());
            } catch (NumberFormatException e) {
                material = null;
            }

            if (material == null || material == Material.AIR || amount < 1) {
                plugin.getLogger().warning("Invalid advent reward for day " + day + ": " + entry);
                continue;
            }
            items.add(new ItemStack(material, Math.min(amount, material.getMaxStackSize())));
        }
        return items;
    }

    private String rewardPath(int day, String key) {
        String base = "advent_calendar.rewards." + day;
        if (!config().contains(base)) {
            base = "advent_calendar.rewards.default";
        }
        return base + "." + key;
    }

    private void launchFirework(Player player) {
        Firework firework = player.getWorld().spawn(player.getLocation(), Firework.class);
        FireworkMeta meta = firework.getFireworkMeta();
        meta.addEffect(FireworkEffect.builder()
                .with(FireworkEffect.Type.STAR)
                .withColor(Color.RED, Color.GREEN)
                .withFade(Color.WHITE)
                .trail(true)
                .build());
        meta.setPower(1);
        firework.setFireworkMeta(meta);
        firework.setMetadata(REWARD_FIREWORK, new FixedMetadataValue(plugin, true));
    }

    private LocalDate today() {
        String zone = config().getString("advent_calendar.timezone");
        try {
            return LocalDate.now(ZoneId.of(zone));
        } catch (DateTimeException e) {
            plugin.getLogger().warning("Invalid timezone in advent_calendar.timezone: " + zone);
            return LocalDate.now();
        }
    }

    private static int slotOf(int day) {
        int index = day - 1;
        return index / 7 * 9 + index % 7 + 1;
    }

    private static int dayAt(int slot) {
        for (int day = 1; day <= DAYS; day++) {
            if (slotOf(day) == slot) return day;
        }
        return 0;
    }

    private String message(String path) {
        return CoralWinter.getConfigLoader().getMessage(path);
    }

    private FileConfiguration config() {
        return CoralWinter.getConfigLoader().getConfig();
    }

    private enum State {
        AVAILABLE("available", null, 0),
        CLAIMED("claimed", "LIME_DYE", 10),
        LOCKED("locked", "GRAY_DYE", 8),
        MISSED("missed", "RED_DYE", 1);

        private final String key;
        private final String dye;
        private final int legacyData;

        State(String key, String dye, int legacyData) {
            this.key = key;
            this.dye = dye;
            this.legacyData = legacyData;
        }

        private ItemStack icon(int amount) {
            if (dye == null) return new ItemStack(Material.CHEST, amount);
            if (dye.equals("RED_DYE") && Material.getMaterial("ROSE_RED") != null) {
                return Compat.dye(amount, "ROSE_RED", legacyData);
            }
            return Compat.dye(amount, dye, legacyData);
        }
    }

    private static class CalendarHolder implements InventoryHolder {
        private Inventory inventory;

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }
}
