package com.kodari.homebase;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Set;

public final class KitCommand implements CommandExecutor {
    private final HomebasePlugin plugin;

    public KitCommand(HomebasePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!plugin.isModuleEnabled("kits")) {
            sender.sendMessage(color("&cKits are currently disabled."));
            return true;
        }
        if (args.length == 0) {
            Set<String> names = plugin.getKitManager().getKitNames();
            sender.sendMessage(color(names.isEmpty() ? "&eNo kits have been created yet."
                    : "&aAvailable kits: &f" + String.join(", ", names)));
            return true;
        }

        String action = args[0].toLowerCase(java.util.Locale.ROOT);
        if (action.equals("rules")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage("This command can only be used in-game.");
                return true;
            }
            if (!sender.hasPermission("homebase.kit.admin")) {
                sender.sendMessage(color("&cYou don't have permission to manage kit rules."));
                return true;
            }
            plugin.getControlPanel().openKitRules(player);
            return true;
        }

        if (action.equals("create") || action.equals("delete")) {
            if (!sender.hasPermission("homebase.kit.admin")) {
                sender.sendMessage(color("&cYou don't have permission to manage kits."));
                return true;
            }
            if (args.length < 2 || !validName(args[1])) {
                sender.sendMessage(color("&cUsage: /kit " + action + " <name> (letters, numbers, _ or -, up to 24 characters)"));
                return true;
            }
            if (action.equals("create")) {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage("Only a player can create a kit from their inventory.");
                    return true;
                }
                if (plugin.getKitManager().createKit(player, args[1])) {
                    player.sendMessage(color("&aCreated kit &f" + args[1] + "&a from your inventory."));
                } else {
                    player.sendMessage(color("&cThe kit could not be saved."));
                }
            } else if (plugin.getKitManager().deleteKit(args[1])) {
                sender.sendMessage(color("&aDeleted kit &f" + args[1] + "&a."));
            } else {
                sender.sendMessage(color("&cNo kit named &f" + args[1] + "&c exists."));
            }
            return true;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage("This command can only be used in-game.");
            return true;
        }
        if (plugin.getKitManager().requiresPermission()
                && !player.hasPermission("homebase.kit.admin")
                && !player.hasPermission("homebase.kit." + action)) {
            player.sendMessage(color("&cYou don't have permission to use that kit."));
            return true;
        }
        if (plugin.getKitManager().giveKit(player, action)) {
            player.sendMessage(color("&aClaimed kit &f" + action + "&a."));
        } else {
            player.sendMessage(color("&cNo kit named &f" + action + "&c exists."));
        }
        return true;
    }

    private boolean validName(String name) {
        return name.matches("[A-Za-z0-9_-]{1,24}");
    }

    private String color(String message) {
        return ChatColor.translateAlternateColorCodes('&', message);
    }
}