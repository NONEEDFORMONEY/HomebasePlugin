package com.kodari.homebase;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.util.Locale;
import java.util.Set;

public final class KitManager {
    private final HomebasePlugin plugin;
    private final File file;
    private final YamlConfiguration data;

    public KitManager(HomebasePlugin plugin) {
        this.plugin = plugin;
        file = new File(plugin.getDataFolder(), "kits.yml");
        if (!plugin.getDataFolder().exists()) {
            plugin.getDataFolder().mkdirs();
        }
        data = YamlConfiguration.loadConfiguration(file);
    }

    public Set<String> getKitNames() {
        ConfigurationSection section = data.getConfigurationSection("kits");
        return section == null ? Set.of() : section.getKeys(false);
    }

    public boolean createKit(Player player, String name) {
        String path = "kits." + normalize(name);
        data.set(path, null);
        PlayerInventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContents().length; slot++) {
            data.set(path + ".contents." + slot, inventory.getItem(slot));
        }
        ItemStack[] armor = inventory.getArmorContents();
        for (int slot = 0; slot < armor.length; slot++) {
            data.set(path + ".armor." + slot, armor[slot]);
        }
        return save();
    }

    public boolean deleteKit(String name) {
        String path = "kits." + normalize(name);
        if (!data.contains(path)) {
            return false;
        }
        data.set(path, null);
        save();
        return true;
    }

    public boolean giveKit(Player player, String name) {
        String path = "kits." + normalize(name);
        ConfigurationSection section = data.getConfigurationSection(path);
        if (section == null) {
            return false;
        }
        PlayerInventory inventory = player.getInventory();
        inventory.clear();
        for (int slot = 0; slot < inventory.getContents().length; slot++) {
            inventory.setItem(slot, section.getItemStack("contents." + slot));
        }
        ItemStack[] armor = new ItemStack[inventory.getArmorContents().length];
        for (int slot = 0; slot < armor.length; slot++) {
            armor[slot] = section.getItemStack("armor." + slot);
        }
        inventory.setArmorContents(armor);
        player.updateInventory();
        return true;
    }

    public boolean requiresPermission() {
        return plugin.getConfig().getBoolean("kits.require-permission", false);
    }

    public void setRequiresPermission(boolean required) {
        plugin.getConfig().set("kits.require-permission", required);
        plugin.saveConfig();
    }

    private String normalize(String name) {
        return name.toLowerCase(Locale.ROOT);
    }

    private boolean save() {
        try {
            data.save(file);
            return true;
        } catch (IOException exception) {
            plugin.getLogger().severe("Could not save kits.yml: " + exception.getMessage());
            return false;
        }
    }
}