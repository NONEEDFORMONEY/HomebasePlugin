package com.kodari.homebase;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;

import java.util.Locale;

public final class BotCommand implements CommandExecutor {
    private final HomebasePlugin plugin;

    public BotCommand(HomebasePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("This command can only be used in-game.");
            return true;
        }
        if (!player.hasPermission("homebase.bot") && !player.hasPermission("homebase.admin")) {
            player.sendMessage(color("&cYou don't have permission to manage combat bots."));
            return true;
        }
        if (!plugin.isModuleEnabled("bots")) {
            player.sendMessage(color("&cCombat bots are currently disabled."));
            return true;
        }
        if (args.length == 0) {
            player.sendMessage(color("&e/bot spawn <sword|archer|mace|spear> [easy|normal|hard|slayer]"));
            player.sendMessage(color("&e/bot list &7| &e/bot target <player> &7| &e/bot stop|resume"));
            player.sendMessage(color("&e/bot remove [all]"));
            return true;
        }

        BotManager manager = plugin.getBotManager();
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "spawn" -> {
                if (args.length < 2) {
                    player.sendMessage(color("&cUsage: /bot spawn <sword|archer|mace|spear> [easy|normal|hard|slayer]"));
                } else if (!manager.spawn(player, args[1], args.length > 2 ? args[2] : "normal")) {
                    player.sendMessage(color("&cChoose sword, archer, mace, or spear, and easy, normal, hard, or slayer."));
                }
            }
            case "list" -> {
                int count = manager.bots(player.getWorld()).size();
                player.sendMessage(color("&aThere are &f" + count + " &aHomebase combat bots in this world."));
            }
            case "target" -> {
                if (args.length < 2) {
                    player.sendMessage(color("&cUsage: /bot target <player>"));
                } else {
                    Player target = player.getServer().getPlayerExact(args[1]);
                    Mob bot = manager.nearestBot(player);
                    if (target == null) {
                        player.sendMessage(color("&cThat player is not online."));
                    } else if (bot == null) {
                        player.sendMessage(color("&cNo combat bot is nearby."));
                    } else {
                        bot.setTarget(target);
                        player.sendMessage(color("&aThe nearest bot is targeting &f" + target.getName() + "&a."));
                    }
                }
            }
            case "stop" -> {
                Mob bot = manager.nearestBot(player);
                if (bot == null) {
                    player.sendMessage(color("&cNo combat bot is nearby."));
                } else {
                    bot.setAI(false);
                    bot.setTarget(null);
                    player.sendMessage(color("&aStopped the nearest bot."));
                }
            }
            case "resume" -> {
                Mob bot = manager.nearestBot(player);
                if (bot == null) {
                    player.sendMessage(color("&cNo combat bot is nearby."));
                } else {
                    bot.setAI(true);
                    bot.setTarget(player);
                    player.sendMessage(color("&aResumed the nearest bot."));
                }
            }
            case "remove" -> {
                if (args.length > 1 && args[1].equalsIgnoreCase("all")) {
                    int removed = manager.removeOwned(player);
                    player.sendMessage(color("&aRemoved &f" + removed + " &aof your bots in this world."));
                } else {
                    Mob bot = manager.nearestBot(player);
                    if (bot == null) {
                        player.sendMessage(color("&cNo combat bot is nearby."));
                    } else {
                        bot.remove();
                        player.sendMessage(color("&aRemoved the nearest combat bot."));
                    }
                }
            }
            default -> player.sendMessage(color("&eUsage: /bot [spawn|list|target|stop|resume|remove]"));
        }
        return true;
    }

    private String color(String message) {
        return ChatColor.translateAlternateColorCodes('&', message);
    }
}