package com.kodari.homebase;

import com.cryptomorin.xseries.XMaterial;
import org.bukkit.ChatColor;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class BotManager implements Listener {
    private final HomebasePlugin plugin;
    private final NamespacedKey botKey;
    private final NamespacedKey ownerKey;
    private final NamespacedKey typeKey;
    private final NamespacedKey skillKey;

    public BotManager(HomebasePlugin plugin) {
        this.plugin = plugin;
        botKey = new NamespacedKey(plugin, "combat_bot");
        ownerKey = new NamespacedKey(plugin, "bot_owner");
        typeKey = new NamespacedKey(plugin, "bot_type");
        skillKey = new NamespacedKey(plugin, "bot_skill");
    }

    public boolean spawn(Player owner, String typeInput, String skillInput) {
        String type = normalizeType(typeInput);
        String skill = normalizeSkill(skillInput);
        if (type == null || skill == null) {
            return false;
        }
        int limit = Math.max(1, plugin.getConfig().getInt("bots.max-per-player", 8));
        if (countOwned(owner) >= limit) {
            owner.sendMessage(color("&cYou have reached your limit of &f" + limit + " &ccombat bots."));
            return true;
        }

        EntityType entityType = type.equals("archer") ? EntityType.SKELETON : EntityType.ZOMBIE;
        Entity spawned = owner.getWorld().spawnEntity(owner.getLocation(), entityType);
        if (!(spawned instanceof Mob bot)) {
            spawned.remove();
            owner.sendMessage(color("&cCould not create that combat bot."));
            return true;
        }
        bot.setPersistent(true);
        bot.setCustomName(color("&c&lHomebase Bot &7[" + title(type) + " / " + title(skill) + "]"));
        bot.setCustomNameVisible(true);
        bot.getPersistentDataContainer().set(botKey, PersistentDataType.BYTE, (byte) 1);
        bot.getPersistentDataContainer().set(ownerKey, PersistentDataType.STRING, owner.getUniqueId().toString());
        bot.getPersistentDataContainer().set(typeKey, PersistentDataType.STRING, type);
        bot.getPersistentDataContainer().set(skillKey, PersistentDataType.STRING, skill);
        equip(bot, type, skill);
        bot.setTarget(owner);
        owner.sendMessage(color("&aSpawned a &f" + title(skill) + " " + title(type) + " &acombat bot."));
        return true;
    }

    public List<Mob> bots(World world) {
        List<Mob> bots = new ArrayList<>();
        for (Entity entity : world.getEntities()) {
            if (entity instanceof Mob mob && isBot(mob)) {
                bots.add(mob);
            }
        }
        return bots;
    }

    public Mob nearestBot(Player player) {
        return player.getNearbyEntities(32, 32, 32).stream()
                .filter(entity -> entity instanceof Mob && isBot(entity))
                .map(entity -> (Mob) entity)
                .min(Comparator.comparingDouble(entity -> entity.getLocation().distanceSquared(player.getLocation())))
                .orElse(null);
    }

    public boolean isBot(Entity entity) {
        return entity.getPersistentDataContainer().has(botKey, PersistentDataType.BYTE);
    }

    public int removeOwned(Player owner) {
        List<Mob> owned = new ArrayList<>();
        for (Mob bot : bots(owner.getWorld())) {
            String ownerId = bot.getPersistentDataContainer().get(ownerKey, PersistentDataType.STRING);
            if (owner.getUniqueId().toString().equals(ownerId)) {
                owned.add(bot);
            }
        }
        owned.forEach(Entity::remove);
        return owned.size();
    }

    private int countOwned(Player owner) {
        int count = 0;
        String ownerId = owner.getUniqueId().toString();
        for (Mob bot : bots(owner.getWorld())) {
            if (ownerId.equals(bot.getPersistentDataContainer().get(ownerKey, PersistentDataType.STRING))) {
                count++;
            }
        }
        return count;
    }

    private void equip(Mob bot, String type, String skill) {
        EntityEquipment equipment = bot.getEquipment();
        if (equipment == null) {
            return;
        }
        String tier = switch (skill) {
            case "easy" -> "LEATHER";
            case "normal" -> "IRON";
            case "hard" -> "DIAMOND";
            default -> "NETHERITE";
        };
        if (type.equals("archer")) {
            equipment.setItemInMainHand(item("BOW", "BOW"));
        } else {
            String weapon = switch (type) {
                case "mace" -> itemName("MACE", "NETHERITE_AXE");
                case "spear" -> itemName("TRIDENT", "IRON_SWORD");
                default -> tier + "_SWORD";
            };
            equipment.setItemInMainHand(item(weapon, "IRON_SWORD"));
        }
        equipment.setHelmet(item(tier + "_HELMET", "IRON_HELMET"));
        equipment.setChestplate(item(tier + "_CHESTPLATE", "IRON_CHESTPLATE"));
        equipment.setLeggings(item(tier + "_LEGGINGS", "IRON_LEGGINGS"));
        equipment.setBoots(item(tier + "_BOOTS", "IRON_BOOTS"));
        equipment.setItemInMainHandDropChance(0.0f);
        equipment.setHelmetDropChance(0.0f);
        equipment.setChestplateDropChance(0.0f);
        equipment.setLeggingsDropChance(0.0f);
        equipment.setBootsDropChance(0.0f);
    }

    private ItemStack item(String name, String fallback) {
        return XMaterial.matchXMaterial(name).map(XMaterial::parseItem)
                .orElseGet(() -> XMaterial.matchXMaterial(fallback).map(XMaterial::parseItem).orElse(null));
    }

    private String itemName(String preferred, String fallback) {
        return XMaterial.matchXMaterial(preferred).isPresent() ? preferred : fallback;
    }

    private String normalizeType(String type) {
        if (type == null) {
            return null;
        }
        return switch (type.toLowerCase(Locale.ROOT)) {
            case "sword", "melee" -> "sword";
            case "archer", "bow" -> "archer";
            case "mace" -> "mace";
            case "spear", "trident" -> "spear";
            default -> null;
        };
    }

    private String normalizeSkill(String skill) {
        if (skill == null) {
            return "normal";
        }
        return switch (skill.toLowerCase(Locale.ROOT)) {
            case "easy", "normal", "hard", "slayer" -> skill.toLowerCase(Locale.ROOT);
            default -> null;
        };
    }

    private String title(String value) {
        return Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }

    private String color(String message) {
        return ChatColor.translateAlternateColorCodes('&', message);
    }

    @EventHandler
    public void onBotDamage(EntityDamageByEntityEvent event) {
        Entity source = event.getDamager();
        if (source instanceof Projectile projectile && projectile.getShooter() instanceof Entity shooter) {
            source = shooter;
        }
        if (!isBot(source)) {
            return;
        }
        if (!plugin.isModuleEnabled("bots")) {
            event.setCancelled(true);
            return;
        }
        String skill = source.getPersistentDataContainer().get(skillKey, PersistentDataType.STRING);
        event.setDamage(event.getDamage() * plugin.getConfig().getDouble("bots.damage." + skill, 1.0));
    }

    @EventHandler
    public void onBotTarget(EntityTargetLivingEntityEvent event) {
        if (isBot(event.getEntity()) && !plugin.isModuleEnabled("bots")) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onBotDeath(EntityDeathEvent event) {
        if (isBot(event.getEntity())) {
            event.getDrops().clear();
            event.setDroppedExp(0);
        }
    }
}