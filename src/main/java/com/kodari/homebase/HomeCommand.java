package com.kodari.homebase;

import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Set;

public final class HomeCommand implements CommandExecutor {
    private final HomebasePlugin plugin;

    public HomeCommand(HomebasePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("This command can only be used in-game.");
            return true;
        }
        if (!plugin.isModuleEnabled("homes")) {
            player.sendMessage(color("&cHomes are currently disabled."));
            return true;
        }

        String commandName = command.getName().toLowerCase(java.util.Locale.ROOT);
        if (commandName.equals("homes")) {
            Set<String> homes = plugin.getHomeManager().getHomeNames(player);
            player.sendMessage(color(homes.isEmpty()
                    ? "&eYou have no homes. Use &f/sethome [name]&e to create one."
                    : "&aYour homes: &f" + String.join(", ", homes)));
            return true;
        }

        if (commandName.equals("sethome")) {
            String name = args.length == 0 ? "home" : args[0];
            if (!validName(name)) {
                player.sendMessage(color("&cUse a home name containing only letters, numbers, _ or - (up to 24 characters)."));
                return true;
            }
            Set<String> homes = plugin.getHomeManager().getHomeNames(player);
            int limit = plugin.getConfig().getInt("homes.max-per-player", 3);
            if (!homes.contains(name.toLowerCase(java.util.Locale.ROOT)) && homes.size() >= limit) {
                player.sendMessage(color("&cYou have reached the limit of " + limit + " homes."));
                return true;
            }
            if (plugin.getHomeManager().setHome(player, name, player.getLocation())) {
                player.sendMessage(color("&aSaved home &f" + name + "&a."));
            } else {
                player.sendMessage(color("&cYour home could not be saved."));
            }
            return true;
        }

        if (commandName.equals("delhome")) {
            String name = args.length == 0 ? "home" : args[0];
            if (plugin.getHomeManager().deleteHome(player, name)) {
                player.sendMessage(color("&aDeleted home &f" + name + "&a."));
            } else {
                player.sendMessage(color("&cYou don't have a home named &f" + name + "&c."));
            }
            return true;
        }

        String name = args.length == 0 ? "home" : args[0];
        Location destination = plugin.getHomeManager().getHome(player, name);
        if (destination == null || destination.getWorld() == null) {
            player.sendMessage(color("&cYou don't have a home named &f" + name + "&c."));
            return true;
        }
        player.teleport(destination);
        player.sendMessage(color("&aTeleported to home &f" + name + "&a."));
        return true;
    }

    private boolean validName(String name) {
        return name.matches("[A-Za-z0-9_-]{1,24}");
    }

    private String color(String message) {
        return ChatColor.translateAlternateColorCodes('&', message);
    }
}