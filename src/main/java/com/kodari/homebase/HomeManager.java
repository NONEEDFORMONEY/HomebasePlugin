package com.kodari.homebase;

import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.Set;
import java.util.UUID;

public final class HomeManager {
    private final HomebasePlugin plugin;
    private final File file;
    private final YamlConfiguration data;

    public HomeManager(HomebasePlugin plugin) {
        this.plugin = plugin;
        file = new File(plugin.getDataFolder(), "homes.yml");
        if (!plugin.getDataFolder().exists()) {
            plugin.getDataFolder().mkdirs();
        }
        data = YamlConfiguration.loadConfiguration(file);
    }

    public boolean setHome(Player player, String name, Location location) {
        String path = homePath(player.getUniqueId(), normalize(name));
        data.set(path, location);
        return save();
    }

    public Location getHome(Player player, String name) {
        return data.getLocation(homePath(player.getUniqueId(), normalize(name)));
    }

    public boolean deleteHome(Player player, String name) {
        String path = homePath(player.getUniqueId(), normalize(name));
        if (!data.contains(path)) {
            return false;
        }
        data.set(path, null);
        save();
        return true;
    }

    public Set<String> getHomeNames(Player player) {
        ConfigurationSection section = data.getConfigurationSection("homes." + player.getUniqueId());
        return section == null ? Set.of() : section.getKeys(false);
    }

    private String homePath(UUID playerId, String name) {
        return "homes." + playerId + "." + name;
    }

    private String normalize(String name) {
        return name.toLowerCase(java.util.Locale.ROOT);
    }

    private boolean save() {
        try {
            data.save(file);
            return true;
        } catch (IOException exception) {
            plugin.getLogger().severe("Could not save homes.yml: " + exception.getMessage());
            return false;
        }
    }
}