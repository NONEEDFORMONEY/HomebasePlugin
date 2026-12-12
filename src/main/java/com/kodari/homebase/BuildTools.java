package com.kodari.homebase;

import com.cryptomorin.xseries.XMaterial;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class BuildTools implements Listener {
    private final HomebasePlugin plugin;
    private final NamespacedKey wandKey;
    private final Map<UUID, Selection> selections = new HashMap<>();
    private final Map<UUID, Map<Location, BlockData>> undo = new HashMap<>();
    private final Map<UUID, Clipboard> clipboards = new HashMap<>();

    public BuildTools(HomebasePlugin plugin) {
        this.plugin = plugin;
        wandKey = new NamespacedKey(plugin, "selection_wand");
    }

    public void giveWand(Player player) {
        ItemStack wand = XMaterial.matchXMaterial("WOODEN_AXE").map(XMaterial::parseItem)
                .orElseGet(() -> XMaterial.matchXMaterial("BARRIER").map(XMaterial::parseItem).orElse(null));
        if (wand == null) {
            player.sendMessage(color("&cCould not create the selection wand."));
            return;
        }
        ItemMeta meta = wand.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(color("&6Homebase Selection Wand"));
            meta.getPersistentDataContainer().set(wandKey, PersistentDataType.BYTE, (byte) 1);
            wand.setItemMeta(meta);
        }
        player.getInventory().addItem(wand);
        player.sendMessage(color("&aWand given. Left-click a block for position 1; right-click for position 2."));
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (!plugin.isModuleEnabled("build-tools")
                || (!player.hasPermission("homebase.build") && !player.hasPermission("homebase.admin"))) {
            return;
        }
        ItemStack item = event.getItem();
        if (item == null || !item.hasItemMeta()
                || !item.getItemMeta().getPersistentDataContainer().has(wandKey, PersistentDataType.BYTE)) {
            return;
        }
        if (event.getAction() != Action.LEFT_CLICK_BLOCK && event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        Block block = event.getClickedBlock();
        if (block == null) {
            return;
        }
        event.setCancelled(true);
        Selection selection = selections.computeIfAbsent(player.getUniqueId(), ignored -> new Selection());
        if (event.getAction() == Action.LEFT_CLICK_BLOCK) {
            selection.first = block.getLocation();
            player.sendMessage(color("&aPosition 1 set to &f" + coordinates(block.getLocation())));
        } else {
            selection.second = block.getLocation();
            player.sendMessage(color("&aPosition 2 set to &f" + coordinates(block.getLocation())));
        }
    }

    public void set(Player player, String materialName) {
        Selection selection = getSelection(player);
        if (selection == null) {
            return;
        }
        org.bukkit.Material material = XMaterial.matchXMaterial(materialName).map(XMaterial::parseMaterial).orElse(null);
        if (material == null) {
            player.sendMessage(color("&cUnknown block: &f" + materialName));
            return;
        }
        if (!withinLimit(player, selection)) {
            return;
        }
        Map<Location, BlockData> previous = new HashMap<>();
        World world = selection.first.getWorld();
        for (int x = minX(selection); x <= maxX(selection); x++) {
            for (int y = minY(selection); y <= maxY(selection); y++) {
                for (int z = minZ(selection); z <= maxZ(selection); z++) {
                    Block block = world.getBlockAt(x, y, z);
                    previous.put(block.getLocation(), block.getBlockData().clone());
                    block.setType(material, false);
                }
            }
        }
        undo.put(player.getUniqueId(), previous);
        player.sendMessage(color("&aSet &f" + previous.size() + " &ablocks to &f" + material.name() + "&a."));
    }

    public void replace(Player player, String fromName, String toName) {
        Selection selection = getSelection(player);
        if (selection == null || !withinLimit(player, selection)) {
            return;
        }
        org.bukkit.Material from = XMaterial.matchXMaterial(fromName).map(XMaterial::parseMaterial).orElse(null);
        org.bukkit.Material to = XMaterial.matchXMaterial(toName).map(XMaterial::parseMaterial).orElse(null);
        if (from == null || to == null) {
            player.sendMessage(color("&cUnknown block in replace arguments."));
            return;
        }
        Map<Location, BlockData> previous = new HashMap<>();
        World world = selection.first.getWorld();
        for (int x = minX(selection); x <= maxX(selection); x++) {
            for (int y = minY(selection); y <= maxY(selection); y++) {
                for (int z = minZ(selection); z <= maxZ(selection); z++) {
                    Block block = world.getBlockAt(x, y, z);
                    if (block.getType() == from) {
                        previous.put(block.getLocation(), block.getBlockData().clone());
                        block.setType(to, false);
                    }
                }
            }
        }
        undo.put(player.getUniqueId(), previous);
        player.sendMessage(color("&aReplaced &f" + previous.size() + " &ablocks."));
    }

    public void walls(Player player, String materialName) {
        applyShape(player, materialName, Shape.WALLS);
    }

    public void outline(Player player, String materialName) {
        applyShape(player, materialName, Shape.OUTLINE);
    }

    public void hollow(Player player, String materialName) {
        applyShape(player, materialName, Shape.HOLLOW);
    }

    private void applyShape(Player player, String materialName, Shape shape) {
        Selection selection = getSelection(player);
        if (selection == null || !withinLimit(player, selection)) {
            return;
        }
        org.bukkit.Material material = XMaterial.matchXMaterial(materialName).map(XMaterial::parseMaterial).orElse(null);
        if (material == null) {
            player.sendMessage(color("&cUnknown block: &f" + materialName));
            return;
        }
        org.bukkit.Material replacement = material;
        if (shape == Shape.HOLLOW) {
            replacement = XMaterial.matchXMaterial("AIR").map(XMaterial::parseMaterial).orElse(null);
            if (replacement == null) {
                player.sendMessage(color("&cCould not resolve air for the hollow operation."));
                return;
            }
        }
        Map<Location, BlockData> previous = new HashMap<>();
        World world = selection.first.getWorld();
        for (int x = minX(selection); x <= maxX(selection); x++) {
            for (int y = minY(selection); y <= maxY(selection); y++) {
                for (int z = minZ(selection); z <= maxZ(selection); z++) {
                    boolean boundary = x == minX(selection) || x == maxX(selection)
                            || y == minY(selection) || y == maxY(selection)
                            || z == minZ(selection) || z == maxZ(selection);
                    boolean selected = switch (shape) {
                        case WALLS -> x == minX(selection) || x == maxX(selection)
                                || z == minZ(selection) || z == maxZ(selection);
                        case OUTLINE -> boundary;
                        case HOLLOW -> true;
                    };
                    if (selected) {
                        Block block = world.getBlockAt(x, y, z);
                        org.bukkit.Material blockMaterial = shape == Shape.HOLLOW && boundary ? material : replacement;
                        previous.put(block.getLocation(), block.getBlockData().clone());
                        block.setType(blockMaterial, false);
                    }
                }
            }
        }
        undo.put(player.getUniqueId(), previous);
        player.sendMessage(color("&aUpdated &f" + previous.size() + " &ablocks with " + shape.name().toLowerCase(java.util.Locale.ROOT) + "&a."));
    }

    public void copy(Player player) {
        Selection selection = getSelection(player);
        if (selection == null || !withinLimit(player, selection)) {
            return;
        }
        Map<Offset, BlockData> blocks = new HashMap<>();
        World world = selection.first.getWorld();
        int originX = minX(selection);
        int originY = minY(selection);
        int originZ = minZ(selection);
        for (int x = originX; x <= maxX(selection); x++) {
            for (int y = originY; y <= maxY(selection); y++) {
                for (int z = originZ; z <= maxZ(selection); z++) {
                    blocks.put(new Offset(x - originX, y - originY, z - originZ),
                            world.getBlockAt(x, y, z).getBlockData().clone());
                }
            }
        }
        clipboards.put(player.getUniqueId(), new Clipboard(blocks));
        player.sendMessage(color("&aCopied &f" + blocks.size() + " &ablocks. Use /hb paste to place them at your feet."));
    }

    public void paste(Player player) {
        Clipboard clipboard = clipboards.get(player.getUniqueId());
        if (clipboard == null) {
            player.sendMessage(color("&cYou don't have a copied selection."));
            return;
        }
        if (clipboard.blocks.size() > maxBlocks()) {
            player.sendMessage(color("&cThis clipboard exceeds the current build limit."));
            return;
        }
        Location origin = player.getLocation().getBlock().getLocation();
        World world = origin.getWorld();
        Map<Location, BlockData> previous = new HashMap<>();
        for (Map.Entry<Offset, BlockData> entry : clipboard.blocks.entrySet()) {
            int y = origin.getBlockY() + entry.getKey().y;
            if (y < world.getMinHeight() || y >= world.getMaxHeight()) {
                player.sendMessage(color("&cThe paste would extend outside the world height."));
                return;
            }
        }
        for (Map.Entry<Offset, BlockData> entry : clipboard.blocks.entrySet()) {
            Offset offset = entry.getKey();
            Block block = world.getBlockAt(origin.getBlockX() + offset.x, origin.getBlockY() + offset.y,
                    origin.getBlockZ() + offset.z);
            previous.put(block.getLocation(), block.getBlockData().clone());
            block.setBlockData(entry.getValue().clone(), false);
        }
        undo.put(player.getUniqueId(), previous);
        player.sendMessage(color("&aPasted &f" + previous.size() + " &ablocks."));
    }

    public void undo(Player player) {
        Map<Location, BlockData> previous = undo.remove(player.getUniqueId());
        if (previous == null || previous.isEmpty()) {
            player.sendMessage(color("&cThere is no build-tool edit to undo."));
            return;
        }
        for (Map.Entry<Location, BlockData> entry : previous.entrySet()) {
            Location location = entry.getKey();
            if (location.getWorld() != null) {
                location.getBlock().setBlockData(entry.getValue().clone(), false);
            }
        }
        player.sendMessage(color("&aUndid the last build-tool edit."));
    }

    private Selection getSelection(Player player) {
        Selection selection = selections.get(player.getUniqueId());
        if (selection == null || selection.first == null || selection.second == null) {
            player.sendMessage(color("&cSelect two blocks with &f/hb wand&c first."));
            return null;
        }
        if (selection.first.getWorld() != selection.second.getWorld()) {
            player.sendMessage(color("&cBoth selection positions must be in the same world."));
            return null;
        }
        return selection;
    }

    private boolean withinLimit(Player player, Selection selection) {
        long volume = (long) (maxX(selection) - minX(selection) + 1)
                * (maxY(selection) - minY(selection) + 1)
                * (maxZ(selection) - minZ(selection) + 1);
        if (volume > maxBlocks()) {
            player.sendMessage(color("&cSelection contains &f" + volume + " &cblocks; the limit is &f" + maxBlocks() + "&c."));
            return false;
        }
        return true;
    }

    private int maxBlocks() {
        return Math.max(1, plugin.getConfig().getInt("build-tools.max-blocks", 4096));
    }

    private int minX(Selection selection) { return Math.min(selection.first.getBlockX(), selection.second.getBlockX()); }
    private int maxX(Selection selection) { return Math.max(selection.first.getBlockX(), selection.second.getBlockX()); }
    private int minY(Selection selection) { return Math.min(selection.first.getBlockY(), selection.second.getBlockY()); }
    private int maxY(Selection selection) { return Math.max(selection.first.getBlockY(), selection.second.getBlockY()); }
    private int minZ(Selection selection) { return Math.min(selection.first.getBlockZ(), selection.second.getBlockZ()); }
    private int maxZ(Selection selection) { return Math.max(selection.first.getBlockZ(), selection.second.getBlockZ()); }

    private String coordinates(Location location) {
        return location.getBlockX() + ", " + location.getBlockY() + ", " + location.getBlockZ();
    }

    private String color(String message) {
        return ChatColor.translateAlternateColorCodes('&', message);
    }

    private static final class Selection {
        private Location first;
        private Location second;
    }

    private enum Shape {
        WALLS,
        OUTLINE,
        HOLLOW
    }

    private record Offset(int x, int y, int z) { }

    private record Clipboard(Map<Offset, BlockData> blocks) { }
}