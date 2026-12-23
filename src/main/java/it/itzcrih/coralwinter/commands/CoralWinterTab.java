package it.itzcrih.coralwinter.commands;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * <a href="https://github.com/itzCrih/CoralWinter">CoralWinter</a>
 * This code is made by
 * @author itzCrih
 */

public class CoralWinterTab implements TabCompleter {

    private static final String[] SUB_COMMANDS = {"reload", "santashovel", "snow", "addsnow", "advent", "stats", "top", "version"};

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        List<String> options = new ArrayList<>();

        if (args.length == 1) {
            for (String subCommand : SUB_COMMANDS) {
                String permission = subCommand.equals("stats") ? "top" : subCommand;
                if (sender.hasPermission("coralwinter.command." + permission)) {
                    options.add(subCommand);
                }
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("snow")
                && sender.hasPermission("coralwinter.command.snow")) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (!(sender instanceof Player) || ((Player) sender).canSee(player)) {
                    options.add(player.getName());
                }
            }
        }

        return StringUtil.copyPartialMatches(args[args.length - 1], options, new ArrayList<>());
    }
}
