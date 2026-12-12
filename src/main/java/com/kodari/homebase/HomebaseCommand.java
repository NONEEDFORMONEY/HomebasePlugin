package com.kodari.homebase;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class HomebaseCommand implements CommandExecutor {
    private final HomebasePlugin plugin;

    public HomebaseCommand(HomebasePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("This command can only be used in-game.");
            return true;
        }
        if (!player.hasPermission("homebase.admin")) {
            player.sendMessage(color("&cYou don't have permission to use Homebase controls."));
            return true;
        }
        if (args.length == 0) {
            plugin.getControlPanel().openMain(player);
            return true;
        }
        if (args[0].equalsIgnoreCase("modes")) {
            plugin.getControlPanel().openModes(player);
            return true;
        }
        if (args[0].equalsIgnoreCase("search")) {
            String query = args.length > 1 ? String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length)) : "";
            plugin.getControlPanel().openModes(player, query);
            return true;
        }
        if (!plugin.isModuleEnabled("build-tools")) {
            player.sendMessage(color("&cBuild tools are currently disabled."));
            return true;
        }
        BuildTools tools = plugin.getBuildTools();
        switch (args[0].toLowerCase(java.util.Locale.ROOT)) {
            case "wand" -> tools.giveWand(player);
            case "set" -> {
                if (args.length < 2) {
                    player.sendMessage(color("&cUsage: /hb set <block>"));
                } else {
                    tools.set(player, args[1]);
                }
            }
            case "replace" -> {
                if (args.length < 3) {
                    player.sendMessage(color("&cUsage: /hb replace <from> <to>"));
                } else {
                    tools.replace(player, args[1], args[2]);
                }
            }
            case "walls" -> {
                if (args.length < 2) {
                    player.sendMessage(color("&cUsage: /hb walls <block>"));
                } else {
                    tools.walls(player, args[1]);
                }
            }
            case "outline" -> {
                if (args.length < 2) {
                    player.sendMessage(color("&cUsage: /hb outline <block>"));
                } else {
                    tools.outline(player, args[1]);
                }
            }
            case "hollow" -> {
                if (args.length < 2) {
                    player.sendMessage(color("&cUsage: /hb hollow <block>"));
                } else {
                    tools.hollow(player, args[1]);
                }
            }
            case "copy" -> tools.copy(player);
            case "paste" -> tools.paste(player);
            case "undo" -> tools.undo(player);
            default -> player.sendMessage(color("&eUsage: /hb [modes|search <feature>|wand|set <block>|replace <from> <to>|walls <block>|outline <block>|hollow <block>|copy|paste|undo]"));
        }
        return true;
    }

    private String color(String message) {
        return ChatColor.translateAlternateColorCodes('&', message);
    }
}