package com.kodari.homebase;

import com.cryptomorin.xseries.XMaterial;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;
import java.util.Locale;

public final class ControlPanel implements Listener {
    private final HomebasePlugin plugin;

    public ControlPanel(HomebasePlugin plugin) {
        this.plugin = plugin;
    }

    public void openMain(Player player) {
        MenuHolder holder = new MenuHolder(MenuType.MAIN);
        Inventory inventory = Bukkit.createInventory(holder, 27, color("&8Homebase Controls"));
        holder.inventory = inventory;
        inventory.setItem(11, moduleItem("homes", "ENDER_PEARL", "Homes", "Save and teleport to personal homes."));
        inventory.setItem(13, moduleItem("kits", "CHEST", "Kits", "Create and claim saved kits."));
        inventory.setItem(15, moduleItem("build-tools", "WOODEN_AXE", "Build Tools", "Selection, shape edits, replace, copy, paste, and undo."));
        inventory.setItem(17, moduleItem("bots", "IRON_SWORD", "Combat Bots", "Spawn and manage Homebase combat bots."));
        inventory.setItem(22, item("ENDER_EYE", "&dSMP Modes", List.of("&7Strength, Bliss, Unstable, and Glitch SMP.", "&eClick to browse mode settings.")));
        player.openInventory(inventory);
    }

    public void openModes(Player player) {
        openModes(player, "");
    }

    public void openModes(Player player, String search) {
        String filter = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        MenuHolder holder = new MenuHolder(MenuType.MODE_LIST, null, filter);
        Inventory inventory = Bukkit.createInventory(holder, 54, color("&8Homebase | Plugins"));
        holder.inventory = inventory;
        decorateFrame(inventory, null);
        inventory.setItem(4, item("BOOK", "&dHomebase SMP", List.of("&7Choose a mode to view its controls.")));
        inventory.setItem(6, item("COMPASS", "&eSearch features", List.of("&7Filter with &f/hb search <word>&7.")));
        inventory.setItem(7, item("SUNFLOWER", "&aRefresh", List.of("&7Refresh this mode browser.")));
        inventory.setItem(8, item("BARRIER", "&cClose", List.of("&7Close this menu.")));
        String[] modes = {"strength", "bliss", "unstable", "glitch"};
        int[] slots = {20, 22, 24, 30};
        boolean any = false;
        for (int i = 0; i < modes.length; i++) {
            String mode = modes[i];
            String name = modeTitle(mode);
            String description = modeDescription(mode);
            if (!filter.isEmpty() && !name.toLowerCase(Locale.ROOT).contains(filter)
                    && !description.toLowerCase(Locale.ROOT).contains(filter)) {
                continue;
            }
            any = true;
            boolean enabled = plugin.getSmpModeManager().isEnabled(mode);
            inventory.setItem(slots[i], item(modeIcon(mode), modeColor(mode) + name,
                    List.of("&7" + description, enabled ? "&aEnabled" : "&cDisabled", "&eClick to open settings", "&eRight-click to toggle")));
        }
        if (!any) {
            inventory.setItem(31, item("BARRIER", "&cNo matching features", List.of("&7Try /hb search <feature> with another term.")));
        }
        inventory.setItem(49, item("PAPER", "&7Page 1 of 1", List.of("&7Homebase SMP mode browser")));
        inventory.setItem(53, item("ARROW", "&fBack", List.of("&7Return to Homebase controls.")));
        player.openInventory(inventory);
    }

    private void openModeDetails(Player player, String mode) {
        MenuHolder holder = new MenuHolder(MenuType.MODE_DETAIL, mode, "");
        Inventory inventory = Bukkit.createInventory(holder, 54, color("&8Homebase | " + modeTitle(mode)));
        holder.inventory = inventory;
        decorateFrame(inventory, mode);
        boolean enabled = plugin.getSmpModeManager().isEnabled(mode);
        inventory.setItem(4, item(modeIcon(mode), modeColor(mode) + modeTitle(mode), List.of("&7" + modeDescription(mode))));
        inventory.setItem(11, item(modeIcon(mode), (enabled ? "&a" : "&c") + modeTitle(mode),
                List.of("&7" + modeDescription(mode), enabled ? "&aEnabled - click to disable" : "&cDisabled - click to enable")));
        inventory.setItem(20, item("BOOK", "&fHow to play", List.of("&7View the mode's commands and rules.")));
        inventory.setItem(22, item("CLOCK", "&cReset settings", List.of("&7Restore this mode's default settings.")));
        inventory.setItem(24, item("COMPARATOR", "&eSettings", List.of("&7Adjust the mode's gameplay values.")));
        List<FeatureSpec> features = featuresFor(mode);
        int[] featureSlots = {29, 31, 33, 38, 40, 42};
        for (int i = 0; i < features.size() && i < featureSlots.length; i++) {
            FeatureSpec feature = features.get(i);
            inventory.setItem(featureSlots[i], item(feature.icon(), modeColor(mode) + feature.title(), List.of("&7" + feature.description(), "&eClick to view")));
        }
        inventory.setItem(49, item("PAPER", "&7Page 1 of 1", List.of("&7Mode feature settings")));
        inventory.setItem(53, item("ARROW", "&fBack to plugins", List.of("&7Return to the mode browser.")));
        player.openInventory(inventory);
    }

    private void openModeHelp(Player player, String mode) {
        MenuHolder holder = new MenuHolder(MenuType.MODE_HELP, mode, "");
        Inventory inventory = Bukkit.createInventory(holder, 54, color("&8Homebase | " + modeTitle(mode) + " | How to play"));
        holder.inventory = inventory;
        decorateFrame(inventory, mode);
        inventory.setItem(4, item("BOOK", modeColor(mode) + "How to play", List.of("&7" + modeTitle(mode))));
        inventory.setItem(22, item(modeIcon(mode), modeColor(mode) + modeTitle(mode), modeHelp(mode)));
        inventory.setItem(53, item("ARROW", "&fBack to settings", List.of("&7Return to the mode page.")));
        player.openInventory(inventory);
    }

    private void openModeSettings(Player player, String mode) {
        MenuHolder holder = new MenuHolder(MenuType.MODE_SETTINGS, mode, "");
        Inventory inventory = Bukkit.createInventory(holder, 54, color("&8Homebase | " + modeTitle(mode) + " | Settings"));
        holder.inventory = inventory;
        decorateFrame(inventory, mode);
        inventory.setItem(4, item("COMPARATOR", modeColor(mode) + "Settings", List.of("&7Click a value to adjust it.")));
        int[] slots = {20, 22, 24, 29, 31, 33};
        List<SettingSpec> settings = settingsFor(mode);
        for (int i = 0; i < settings.size(); i++) {
            SettingSpec setting = settings.get(i);
            int value = plugin.getConfig().getInt("modes." + mode + "." + setting.path(), setting.defaultValue());
            inventory.setItem(slots[i], item("PAPER", "&e" + setting.label(), List.of(
                    "&7Current value: &f" + value,
                    "&eLeft-click to increase by " + setting.step(),
                    "&eRight-click to decrease by " + setting.step())));
        }
        inventory.setItem(53, item("ARROW", "&fBack to mode", List.of("&7Return to mode controls.")));
        player.openInventory(inventory);
    }

    private void openModeFeature(Player player, String mode, FeatureSpec feature) {
        MenuHolder holder = new MenuHolder(MenuType.MODE_FEATURE, mode, feature.id());
        Inventory inventory = Bukkit.createInventory(holder, 54, color("&8Homebase | " + modeTitle(mode) + " | " + feature.title()));
        holder.inventory = inventory;
        decorateFrame(inventory, mode);
        inventory.setItem(4, item(feature.icon(), modeColor(mode) + feature.title(), List.of("&7" + feature.description())));
        inventory.setItem(22, item(feature.icon(), modeColor(mode) + feature.title(), featureDetails(mode, feature.id())));
        if (feature.id().equals("kit-rules")) {
            inventory.setItem(31, item("PAPER", "&eOpen kit rules", List.of("&7Change the kit permission requirement.")));
        }
        inventory.setItem(53, item("ARROW", "&fBack to mode", List.of("&7Return to mode controls.")));
        player.openInventory(inventory);
    }

    public void openKitRules(Player player) {
        MenuHolder holder = new MenuHolder(MenuType.KIT_RULES);
        Inventory inventory = Bukkit.createInventory(holder, 9, color("&8Homebase Kit Rules"));
        holder.inventory = inventory;
        boolean required = plugin.getKitManager().requiresPermission();
        inventory.setItem(4, item("PAPER", "&eKit permission required", List.of(
                "&7Require homebase.kit.<kit> to claim kits.",
                required ? "&aEnabled - click to disable" : "&cDisabled - click to enable")));
        inventory.setItem(8, item("ARROW", "&fBack to controls", List.of("&7Return to the Homebase panel.")));
        player.openInventory(inventory);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof MenuHolder holder)) {
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (isModeMenu(holder.type) && !player.hasPermission("homebase.admin")) {
            player.closeInventory();
            return;
        }
        if (isModeMenu(holder.type) && handleSidebarNavigation(player, event.getRawSlot())) {
            return;
        }
        if (holder.type == MenuType.MAIN) {
            if (!player.hasPermission("homebase.admin")) {
                player.closeInventory();
                return;
            }
            String module = switch (event.getRawSlot()) {
                case 11 -> "homes";
                case 13 -> "kits";
                case 15 -> "build-tools";
                case 17 -> "bots";
                default -> null;
            };
            if (module != null) {
                plugin.setModuleEnabled(module, !plugin.isModuleEnabled(module));
                openMain(player);
            } else if (event.getRawSlot() == 22) {
                openModes(player);
            }
            return;
        }

        if (holder.type == MenuType.MODE_LIST) {
            if (event.getRawSlot() == 53) {
                openMain(player);
                return;
            }
            if (event.getRawSlot() == 8) {
                player.closeInventory();
                return;
            }
            if (event.getRawSlot() == 7) {
                openModes(player, holder.filter);
                return;
            }
            String mode = modeAtSlot(event.getRawSlot());
            if (mode != null && (holder.filter.isEmpty() || modeTitle(mode).toLowerCase(Locale.ROOT).contains(holder.filter)
                    || modeDescription(mode).toLowerCase(Locale.ROOT).contains(holder.filter))) {
                if (event.isRightClick()) {
                    plugin.getConfig().set("modes." + mode + ".enabled", !plugin.getSmpModeManager().isEnabled(mode));
                    plugin.saveConfig();
                    plugin.getSmpModeManager().refreshOnlinePlayers();
                    openModes(player, holder.filter);
                } else {
                    openModeDetails(player, mode);
                }
            }
            return;
        }

        if (holder.type == MenuType.MODE_DETAIL && player.hasPermission("homebase.admin")) {
            String mode = holder.mode;
            switch (event.getRawSlot()) {
                case 8 -> player.closeInventory();
                case 11 -> {
                    plugin.getConfig().set("modes." + mode + ".enabled", !plugin.getSmpModeManager().isEnabled(mode));
                    plugin.saveConfig();
                    plugin.getSmpModeManager().refreshOnlinePlayers();
                    openModeDetails(player, mode);
                }
                case 20 -> openModeHelp(player, mode);
                case 22 -> {
                    resetMode(mode);
                    openModeDetails(player, mode);
                }
                case 24 -> openModeSettings(player, mode);
                case 53 -> openModes(player);
                default -> {
                    FeatureSpec feature = featureAtSlot(mode, event.getRawSlot());
                    if (feature != null) {
                        openModeFeature(player, mode, feature);
                    }
                }
            }
            return;
        }

        if (holder.type == MenuType.MODE_HELP && player.hasPermission("homebase.admin")) {
            if (event.getRawSlot() == 53) {
                openModeDetails(player, holder.mode);
            }
            return;
        }

        if (holder.type == MenuType.MODE_SETTINGS && player.hasPermission("homebase.admin")) {
            if (event.getRawSlot() == 53) {
                openModeDetails(player, holder.mode);
                return;
            }
            int[] slots = {20, 22, 24, 29, 31, 33};
            int index = -1;
            for (int i = 0; i < slots.length; i++) {
                if (slots[i] == event.getRawSlot()) {
                    index = i;
                    break;
                }
            }
            List<SettingSpec> settings = settingsFor(holder.mode);
            if (index >= 0 && index < settings.size()) {
                adjustSetting(player, holder.mode, settings.get(index), event.isRightClick() ? -1 : 1);
                openModeSettings(player, holder.mode);
            }
            return;
        }

        if (holder.type == MenuType.MODE_FEATURE && player.hasPermission("homebase.admin")) {
            if (event.getRawSlot() == 53) {
                openModeDetails(player, holder.mode);
            } else if (event.getRawSlot() == 31 && holder.filter.equals("kit-rules")) {
                openKitRules(player);
            }
            return;
        }

        if (holder.type == MenuType.KIT_RULES && player.hasPermission("homebase.kit.admin")) {
            if (event.getRawSlot() == 4) {
                plugin.getKitManager().setRequiresPermission(!plugin.getKitManager().requiresPermission());
                openKitRules(player);
            } else if (event.getRawSlot() == 8) {
                openMain(player);
            }
        }
    }

    private void decorateFrame(Inventory inventory, String mode) {
        ItemStack background = item("BLACK_STAINED_GLASS_PANE", " ", List.of());
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            inventory.setItem(slot, background);
        }
        inventory.setItem(0, navigationItem("NETHER_STAR", "Homebase", false));
        inventory.setItem(9, navigationItem("OAK_DOOR", "Home", false));
        inventory.setItem(18, navigationItem("IRON_SWORD", "Combat", false));
        inventory.setItem(27, navigationItem("CHEST", "Items", false));
        inventory.setItem(36, navigationItem("GRASS_BLOCK", "World", false));
        inventory.setItem(45, navigationItem("PLAYER_HEAD", "Players", false));
        inventory.setItem(1, navigationItem("IRON_HELMET", "Staff", false));
        inventory.setItem(10, item("BOOKSHELF", (mode == null ? "&d" : modeColor(mode)) + "&lPlugins", List.of("&dSelected")));
        inventory.setItem(19, navigationItem("WITHER_SKELETON_SKULL", "Bosses", false));
        inventory.setItem(28, navigationItem("BRICKS", "Structures", false));
    }

    private ItemStack navigationItem(String icon, String title, boolean selected) {
        return item(icon, selected ? "&d&l" + title : "&7" + title,
                List.of(selected ? "&dSelected" : "&7Open " + title.toLowerCase(Locale.ROOT)));
    }

    private boolean handleSidebarNavigation(Player player, int slot) {
        switch (slot) {
            case 0, 9 -> openMain(player);
            case 1 -> player.sendMessage(color("&7Staff tools are available through Homebase admin permissions."));
            case 10 -> openModes(player);
            case 18 -> player.sendMessage(color("&7Combat bots: &f/bot spawn|list|target|stop|resume|remove"));
            case 19 -> player.sendMessage(color("&cBoss controls aren't included in this Homebase approximation."));
            case 27 -> openKitRules(player);
            case 28 -> player.sendMessage(color("&cStructure tools aren't included in this Homebase approximation."));
            case 36 -> player.sendMessage(color("&7World tools: use &f/hb wand&7, &f/hb set&7, &f/hb replace&7, &f/hb copy&7, and &f/hb paste&7."));
            case 45 -> player.sendMessage(color("&7Player homes: &f/home&7, &f/sethome&7, &f/delhome&7, and &f/homes&7."));
            default -> {
                return false;
            }
        }
        return true;
    }

    private boolean isModeMenu(MenuType type) {
        return switch (type) {
            case MODE_LIST, MODE_DETAIL, MODE_SETTINGS, MODE_HELP, MODE_FEATURE -> true;
            default -> false;
        };
    }

    private List<FeatureSpec> featuresFor(String mode) {
        return switch (mode) {
            case "strength" -> List.of(
                    new FeatureSpec("weapons", "Weapons", "DIAMOND_SWORD", "Strength changes combat power."),
                    new FeatureSpec("kit-rules", "Kit Rules", "DIAMOND_CHESTPLATE", "Manage whether kits require permission."),
                    new FeatureSpec("kit-inventory", "Kit Inventory", "CHEST", "View how to manage and claim kits."));
            case "bliss" -> List.of(
                    new FeatureSpec("gem-powers", "Gem powers", "AMETHYST_SHARD", "Each gem has a passive and an active power."),
                    new FeatureSpec("kit-rules", "Kit Rules", "DIAMOND_CHESTPLATE", "Manage whether kits require permission."),
                    new FeatureSpec("kit-inventory", "Kit Inventory", "CHEST", "View how to manage and claim kits."));
            case "unstable" -> List.of(
                    new FeatureSpec("rods", "Rods and Totem", "FISHING_ROD", "The Unstable orbital rod is available."),
                    new FeatureSpec("rules", "Rules", "WRITABLE_BOOK", "Review orbital strike settings."),
                    new FeatureSpec("far-lands", "Far Lands", "MAP", "This world feature isn't implemented here."),
                    new FeatureSpec("underworld", "Underworld", "NETHERRACK", "This world feature isn't implemented here."));
            case "glitch" -> List.of(
                    new FeatureSpec("glitches", "Glitches", "PRISMARINE_CRYSTALS", "Browse the consumable glitch mechanic."),
                    new FeatureSpec("general", "General", "WRITABLE_BOOK", "Review the Glitch SMP settings."),
                    new FeatureSpec("advancements", "Advancements", "NETHER_STAR", "Advancement configuration isn't implemented here."),
                    new FeatureSpec("players", "Players", "PLAYER_HEAD", "Player management for this mode isn't implemented here."));
            default -> List.of();
        };
    }

    private FeatureSpec featureAtSlot(String mode, int slot) {
        int[] slots = {29, 31, 33, 38, 40, 42};
        List<FeatureSpec> features = featuresFor(mode);
        for (int i = 0; i < features.size() && i < slots.length; i++) {
            if (slots[i] == slot) {
                return features.get(i);
            }
        }
        return null;
    }

    private List<String> featureDetails(String mode, String feature) {
        return switch (feature) {
            case "weapons" -> List.of("&7Kills raise your strength; deaths lower it.", "&7Adjust the range and gains in Settings.", "&7Check your current value with &f/smp stats&7.");
            case "kit-rules" -> List.of("&7Configure the kit permission requirement.", "&7Use the button below to open kit rules.");
            case "kit-inventory" -> List.of("&7Players claim a saved kit with &f/kit <name>&7.", "&7Admins can create kits with &f/kit create <name>&7.");
            case "gem-powers" -> List.of("&7Amethyst: speed passive, jump power.", "&7Emerald: regeneration passive, resistance power.", "&7Ruby: strength passive, fire resistance power.", "&7Sapphire: water breathing passive, night vision power.", "&7Choose with &f/smp gem <name>&7; activate with &f/smp power&7.");
            case "rods" -> List.of("&7Get the orbital strike rod with &f/smp rod&7.", "&7Range, damage, and cooldown are adjustable in Settings.", "&cThe Totem feature from the showcase isn't implemented.");
            case "rules" -> List.of("&7Orbital strike range, damage, and cooldown are configurable.", "&7Change them in the mode's Settings page.");
            case "far-lands", "underworld" -> List.of("&cThis showcase feature isn't implemented in this approximation.");
            case "glitches" -> List.of("&721 random effect types can be earned from player kills.", "&7Right-click a glitch shard to consume its effect.", "&7Glitch items drop on death, including with keep-inventory.");
            case "general" -> List.of("&7The active effect duration is configurable in Settings.", "&7Use &f/smp glitches&7 to check your carried glitches.");
            case "advancements" -> List.of("&cAdvancement goals and rewards aren't implemented here.");
            case "players" -> List.of("&cPer-player mode administration isn't implemented here.");
            default -> List.of("&7" + modeTitle(mode));
        };
    }

    private String modeColor(String mode) {
        return switch (mode) {
            case "strength" -> "&c";
            case "bliss" -> "&d";
            case "unstable" -> "&5";
            case "glitch" -> "&b";
            default -> "&f";
        };
    }

    private void adjustSetting(Player player, String mode, SettingSpec setting, int direction) {
        String path = "modes." + mode + "." + setting.path();
        int current = plugin.getConfig().getInt(path, setting.defaultValue());
        int value = Math.max(setting.minimum(), Math.min(setting.maximum(), current + setting.step() * direction));
        if (mode.equals("strength") && setting.path().equals("min")
                && value >= plugin.getConfig().getInt("modes.strength.max", 5)) {
            player.sendMessage(color("&cMinimum strength must stay below maximum strength."));
            return;
        }
        if (mode.equals("strength") && setting.path().equals("max")
                && value <= plugin.getConfig().getInt("modes.strength.min", -3)) {
            player.sendMessage(color("&cMaximum strength must stay above minimum strength."));
            return;
        }
        plugin.getConfig().set(path, value);
        plugin.saveConfig();
        plugin.getSmpModeManager().refreshOnlinePlayers();
    }

    private void resetMode(String mode) {
        plugin.getConfig().set("modes." + mode + ".enabled", false);
        for (SettingSpec setting : settingsFor(mode)) {
            plugin.getConfig().set("modes." + mode + "." + setting.path(), setting.defaultValue());
        }
        plugin.saveConfig();
        plugin.getSmpModeManager().refreshOnlinePlayers();
    }

    private List<SettingSpec> settingsFor(String mode) {
        return switch (mode) {
            case "strength" -> List.of(
                    new SettingSpec("min", "Minimum strength", -10, -1, 1, -3),
                    new SettingSpec("max", "Maximum strength", 1, 10, 1, 5),
                    new SettingSpec("kill-gain", "Strength per kill", 0, 5, 1, 1),
                    new SettingSpec("death-loss", "Strength lost on death", 0, 5, 1, 1));
            case "bliss" -> List.of(
                    new SettingSpec("energy.max", "Maximum energy", 10, 500, 10, 100),
                    new SettingSpec("energy.kill-gain", "Energy per kill", 0, 50, 1, 10),
                    new SettingSpec("energy.death-loss", "Energy lost on death", 0, 50, 1, 10),
                    new SettingSpec("energy.power-cost", "Power energy cost", 10, 100, 10, 50),
                    new SettingSpec("energy.power-duration-seconds", "Power duration (seconds)", 3, 60, 1, 10));
            case "unstable" -> List.of(
                    new SettingSpec("cooldown-seconds", "Orbital cooldown (seconds)", 5, 300, 5, 30),
                    new SettingSpec("range", "Orbital range", 8, 128, 8, 48),
                    new SettingSpec("damage", "Orbital damage", 1, 40, 1, 8));
            case "glitch" -> List.of(
                    new SettingSpec("effects-duration-seconds", "Glitch duration (seconds)", 3, 60, 1, 10));
            default -> List.of();
        };
    }

    private String modeAtSlot(int slot) {
        return switch (slot) {
            case 20 -> "strength";
            case 22 -> "bliss";
            case 24 -> "unstable";
            case 30 -> "glitch";
            default -> null;
        };
    }

    private String modeTitle(String mode) {
        return switch (mode) {
            case "strength" -> "Strength SMP";
            case "bliss" -> "Bliss SMP";
            case "unstable" -> "Unstable SMP";
            case "glitch" -> "Glitch SMP";
            default -> "SMP Mode";
        };
    }

    private String modeIcon(String mode) {
        return switch (mode) {
            case "strength" -> "IRON_SWORD";
            case "bliss" -> "AMETHYST_SHARD";
            case "unstable" -> "FISHING_ROD";
            case "glitch" -> "PRISMARINE_CRYSTALS";
            default -> "PAPER";
        };
    }

    private String modeDescription(String mode) {
        return switch (mode) {
            case "strength" -> "Kills increase strength; every death removes strength.";
            case "bliss" -> "Choose a gem for a passive and power; kills earn energy.";
            case "unstable" -> "Use the Orbital Rod to strike a targeted area.";
            case "glitch" -> "Kills award one of 21 consumable glitches that drop on death.";
            default -> "Homebase SMP feature.";
        };
    }

    private List<String> modeHelp(String mode) {
        return switch (mode) {
            case "strength" -> List.of("&7Kills add strength; deaths remove it.", "&7Configure the minimum, maximum, kill gain, and death loss here.", "&7Players can view their score with &f/smp stats&7.");
            case "bliss" -> List.of("&7Choose a gem with &f/smp gem <name>&7.", "&7Kills grant energy and deaths remove energy.", "&7Use &f/smp power &7when you have enough energy.", "&7Gems: amethyst, emerald, ruby, sapphire.");
            case "unstable" -> List.of("&7Get the custom rod with &f/smp rod&7.", "&7Right-click a block to strike nearby targets.", "&7Range, damage, and cooldown are configurable.");
            case "glitch" -> List.of("&7Player kills award one of 21 random glitch effects.", "&7Right-click a glitch shard to fire its effect.", "&7Glitch items drop on death even with keep-inventory enabled.", "&7Use &f/smp glitches &7to check your stash.");
            default -> List.of("&7Homebase SMP feature.");
        };
    }

    private ItemStack moduleItem(String module, String material, String title, String description) {
        boolean enabled = plugin.isModuleEnabled(module);
        return item(material, (enabled ? "&a" : "&c") + title,
                List.of("&7" + description, enabled ? "&aEnabled - click to disable" : "&cDisabled - click to enable"));
    }

    private ItemStack item(String material, String title, List<String> lore) {
        ItemStack stack = XMaterial.matchXMaterial(material).map(XMaterial::parseItem)
                .orElseGet(() -> XMaterial.matchXMaterial("BARRIER").map(XMaterial::parseItem).orElse(null));
        if (stack == null) {
            return null;
        }
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(color(title));
            meta.setLore(lore.stream().map(this::color).toList());
            stack.setItemMeta(meta);
        }
        return stack;
    }

    private String color(String message) {
        return ChatColor.translateAlternateColorCodes('&', message);
    }

    private record SettingSpec(String path, String label, int minimum, int maximum, int step, int defaultValue) {
    }

    private enum MenuType {
        MAIN,
        KIT_RULES,
        MODE_LIST,
        MODE_DETAIL,
        MODE_SETTINGS,
        MODE_HELP,
        MODE_FEATURE
    }

    private record FeatureSpec(String id, String title, String icon, String description) {
    }

    private static final class MenuHolder implements InventoryHolder {
        private final MenuType type;
        private final String mode;
        private final String filter;
        private Inventory inventory;

        private MenuHolder(MenuType type) {
            this(type, null, "");
        }

        private MenuHolder(MenuType type, String mode, String filter) {
            this.type = type;
            this.mode = mode;
            this.filter = filter;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }
}