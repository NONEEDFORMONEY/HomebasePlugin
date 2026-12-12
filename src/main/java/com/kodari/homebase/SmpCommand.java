package com.kodari.homebase;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class SmpCommand implements CommandExecutor {
    private final HomebasePlugin plugin;

    public SmpCommand(HomebasePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("This command can only be used in-game.");
            return true;
        }
        SmpModeManager modes = plugin.getSmpModeManager();
        if (args.length == 0 || args[0].equalsIgnoreCase("stats")) {
            player.sendMessage(color("&8&m------&r &dHomebase SMP &8&m------"));
            player.sendMessage(color("&7Strength: &f" + modes.getStrength(player)));
            player.sendMessage(color("&7Bliss gem: &f" + (modes.getGem(player) == null ? "none" : modes.getGem(player))
                    + " &7| Energy: &f" + modes.getEnergy(player)));
            player.sendMessage(color("&7Glitches: &f" + modes.getGlitchCount(player)));
            player.sendMessage(color("&7Use &f/smp gem <name>&7, &f/smp power&7, or &f/smp rod&7."));
            return true;
        }
        switch (args[0].toLowerCase(java.util.Locale.ROOT)) {
            case "gem" -> {
                if (args.length < 2) {
                    player.sendMessage(color("&eUsage: /smp gem <amethyst|emerald|ruby|sapphire>"));
                } else {
                    modes.selectGem(player, args[1]);
                }
            }
            case "power" -> modes.useBlissPower(player);
            case "rod" -> modes.giveUnstableRod(player);
            case "glitches" -> player.sendMessage(color("&dYou are carrying &f" + modes.getGlitchCount(player) + " &dglitch(es)."));
            case "modes" -> {
                if (!player.hasPermission("homebase.admin")) {
                    player.sendMessage(color("&cYou don't have permission to configure SMP modes."));
                } else {
                    plugin.getControlPanel().openModes(player);
                }
            }
            default -> player.sendMessage(color("&eUsage: /smp [stats|gem <name>|power|rod|glitches|modes]"));
        }
        return true;
    }

    private String color(String message) {
        return ChatColor.translateAlternateColorCodes('&', message);
    }
}