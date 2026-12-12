package com.kodari.homebase;

import com.cryptomorin.xseries.XMaterial;
import com.cryptomorin.xseries.XPotion;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

public final class SmpModeManager implements Listener {
    private static final List<String> GEMS = List.of("amethyst", "emerald", "ruby", "sapphire");
    private static final String[] GLITCH_EFFECTS = {
            "STRENGTH", "SPEED", "JUMP_BOOST", "REGENERATION", "RESISTANCE", "FIRE_RESISTANCE",
            "WATER_BREATHING", "NIGHT_VISION", "HASTE", "ABSORPTION", "SLOW_FALLING", "INVISIBILITY",
            "POISON", "WEAKNESS", "SLOWNESS", "MINING_FATIGUE", "BLINDNESS", "NAUSEA", "WITHER",
            "GLOWING", "SATURATION"
    };

    private final HomebasePlugin plugin;
    private final NamespacedKey strengthKey;
    private final NamespacedKey energyKey;
    private final NamespacedKey gemKey;
    private final NamespacedKey rodKey;
    private final NamespacedKey glitchKey;
    private final Map<UUID, Long> unstableCooldowns = new ConcurrentHashMap<>();

    public SmpModeManager(HomebasePlugin plugin) {
        this.plugin = plugin;
        strengthKey = new NamespacedKey(plugin, "smp_strength");
        energyKey = new NamespacedKey(plugin, "bliss_energy");
        gemKey = new NamespacedKey(plugin, "bliss_gem");
        rodKey = new NamespacedKey(plugin, "unstable_rod");
        glitchKey = new NamespacedKey(plugin, "glitch_id");
        plugin.getServer().getScheduler().runTaskTimer(plugin, this::applyGemPassives, 20L, 40L);
    }

    public boolean isEnabled(String mode) {
        return plugin.getConfig().getBoolean("modes." + mode + ".enabled", false);
    }

    public int getStrength(Player player) {
        return player.getPersistentDataContainer().getOrDefault(strengthKey, PersistentDataType.INTEGER, 0);
    }

    public int getEnergy(Player player) {
        return player.getPersistentDataContainer().getOrDefault(energyKey, PersistentDataType.INTEGER, 0);
    }

    public String getGem(Player player) {
        return player.getPersistentDataContainer().get(gemKey, PersistentDataType.STRING);
    }

    public int getGlitchCount(Player player) {
        int count = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (isGlitch(item)) {
                count += item.getAmount();
            }
        }
        return count;
    }

    public void refreshOnlinePlayers() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            applyStrength(player);
            applyGemPassive(player);
        }
    }

    public boolean selectGem(Player player, String input) {
        String gem = input == null ? "" : input.toLowerCase(Locale.ROOT);
        if (!isEnabled("bliss")) {
            player.sendMessage(color("&cBliss SMP is disabled."));
            return false;
        }
        if (!GEMS.contains(gem)) {
            player.sendMessage(color("&eChoose a gem: &famethyst, emerald, ruby, or sapphire."));
            return false;
        }
        player.getPersistentDataContainer().set(gemKey, PersistentDataType.STRING, gem);
        applyGemPassive(player);
        player.sendMessage(color("&dYour Bliss gem is now &f" + title(gem) + "&d."));
        return true;
    }

    public boolean useBlissPower(Player player) {
        if (!isEnabled("bliss")) {
            player.sendMessage(color("&cBliss SMP is disabled."));
            return false;
        }
        String gem = getGem(player);
        if (gem == null || !GEMS.contains(gem)) {
            player.sendMessage(color("&eChoose your gem first with &f/smp gem <amethyst|emerald|ruby|sapphire>&e."));
            return false;
        }
        int cost = Math.max(1, plugin.getConfig().getInt("modes.bliss.energy.power-cost", 50));
        int energy = getEnergy(player);
        if (energy < cost) {
            player.sendMessage(color("&cYou need &f" + cost + " &cenergy to use your power. Current: &f" + energy));
            return false;
        }
        player.getPersistentDataContainer().set(energyKey, PersistentDataType.INTEGER, energy - cost);
        int duration = Math.max(1, plugin.getConfig().getInt("modes.bliss.energy.power-duration-seconds", 10)) * 20;
        String effect = switch (gem) {
            case "amethyst" -> "JUMP_BOOST";
            case "emerald" -> "RESISTANCE";
            case "ruby" -> "FIRE_RESISTANCE";
            default -> "NIGHT_VISION";
        };
        applyEffect(player, effect, duration, 1);
        player.sendMessage(color("&dYou used your &f" + title(gem) + " &dpower. &7(" + (energy - cost) + " energy left)"));
        return true;
    }

    public void giveUnstableRod(Player player) {
        if (!isEnabled("unstable")) {
            player.sendMessage(color("&cUnstable SMP is disabled."));
            return;
        }
        ItemStack rod = item("FISHING_ROD");
        if (rod == null) {
            player.sendMessage(color("&cCould not create the Unstable rod."));
            return;
        }
        ItemMeta meta = rod.getItemMeta();
        if (meta == null) {
            return;
        }
        meta.setDisplayName(color("&5&lUnstable Orbital Rod"));
        meta.setLore(List.of(color("&7Right-click a block to call an orbital strike."), color("&8Homebase SMP")));
        meta.getPersistentDataContainer().set(rodKey, PersistentDataType.BYTE, (byte) 1);
        rod.setItemMeta(meta);
        Map<Integer, ItemStack> overflow = player.getInventory().addItem(rod);
        overflow.values().forEach(stack -> player.getWorld().dropItemNaturally(player.getLocation(), stack));
        player.sendMessage(color("&dYou received the Unstable Orbital Rod."));
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        applyStrength(event.getPlayer());
        applyGemPassive(event.getPlayer());
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            applyStrength(event.getPlayer());
            applyGemPassive(event.getPlayer());
        });
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        if (isEnabled("strength")) {
            int next = Math.max(plugin.getConfig().getInt("modes.strength.min", -3),
                    getStrength(player) - Math.max(0, plugin.getConfig().getInt("modes.strength.death-loss", 1)));
            setStrength(player, next);
            player.sendMessage(color("&cStrength decreased to &f" + next + "&c."));
        }
        if (isEnabled("bliss")) {
            changeEnergy(player, -Math.max(0, plugin.getConfig().getInt("modes.bliss.energy.death-loss", 10)));
        }

        Player killer = player.getKiller();
        if (killer != null && killer != player) {
            if (isEnabled("strength")) {
                int next = Math.min(plugin.getConfig().getInt("modes.strength.max", 5),
                        getStrength(killer) + Math.max(0, plugin.getConfig().getInt("modes.strength.kill-gain", 1)));
                setStrength(killer, next);
                killer.sendMessage(color("&aStrength increased to &f" + next + "&a."));
            }
            if (isEnabled("bliss")) {
                changeEnergy(killer, Math.max(0, plugin.getConfig().getInt("modes.bliss.energy.kill-gain", 10)));
            }
            if (isEnabled("glitch")) {
                giveGlitch(killer, ThreadLocalRandom.current().nextInt(1, GLITCH_EFFECTS.length + 1));
            }
        }

        if (isEnabled("glitch") && event.getKeepInventory()) {
            ItemStack[] contents = player.getInventory().getContents();
            for (int slot = 0; slot < contents.length; slot++) {
                ItemStack stack = contents[slot];
                if (isGlitch(stack)) {
                    event.getDrops().add(stack.clone());
                    player.getInventory().setItem(slot, null);
                }
            }
        }
    }

    @EventHandler
    public void onSpecialItemUse(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || !isRightClick(event.getAction())) {
            return;
        }
        Player player = event.getPlayer();
        ItemStack held = player.getInventory().getItemInMainHand();
        if (isUnstableRod(held) && isEnabled("unstable")) {
            event.setCancelled(true);
            useUnstableRod(player);
            return;
        }
        Integer glitchId = glitchId(held);
        if (glitchId != null && isEnabled("glitch")) {
            event.setCancelled(true);
            useGlitch(player, glitchId);
        }
    }

    private void setStrength(Player player, int strength) {
        player.getPersistentDataContainer().set(strengthKey, PersistentDataType.INTEGER, strength);
        applyStrength(player);
    }

    private void applyStrength(Player player) {
        removeStrengthEffects(player);
        if (!isEnabled("strength")) {
            return;
        }
        int strength = getStrength(player);
        if (strength > 0) {
            applyEffect(player, "STRENGTH", 2400, strength - 1);
        } else if (strength < 0) {
            applyEffect(player, "WEAKNESS", 2400, Math.abs(strength) - 1);
        }
    }

    private void removeStrengthEffects(Player player) {
        for (PotionEffect effect : player.getActivePotionEffects()) {
            String name = effect.getType().getName().toUpperCase(Locale.ROOT);
            if (name.equals("STRENGTH") || name.equals("INCREASE_DAMAGE") || name.equals("WEAKNESS")) {
                player.removePotionEffect(effect.getType());
            }
        }
    }

    private void changeEnergy(Player player, int amount) {
        int max = Math.max(0, plugin.getConfig().getInt("modes.bliss.energy.max", 100));
        int energy = Math.max(0, Math.min(max, getEnergy(player) + amount));
        player.getPersistentDataContainer().set(energyKey, PersistentDataType.INTEGER, energy);
        if (amount > 0) {
            player.sendMessage(color("&dBliss energy: &f" + energy + "&7/&f" + max));
        }
    }

    private void applyGemPassives() {
        if (!isEnabled("bliss")) {
            return;
        }
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            applyGemPassive(player);
        }
    }

    private void applyGemPassive(Player player) {
        if (!isEnabled("bliss")) {
            return;
        }
        String gem = getGem(player);
        if (gem == null) {
            return;
        }
        String effect = switch (gem) {
            case "amethyst" -> "SPEED";
            case "emerald" -> "REGENERATION";
            case "ruby" -> "STRENGTH";
            case "sapphire" -> "WATER_BREATHING";
            default -> null;
        };
        if (effect != null) {
            applyEffect(player, effect, 60, 0);
        }
    }

    private void useUnstableRod(Player player) {
        long now = System.currentTimeMillis();
        long readyAt = unstableCooldowns.getOrDefault(player.getUniqueId(), 0L);
        if (readyAt > now) {
            player.sendMessage(color("&cOrbital strike recharging: &f" + Math.max(1, (readyAt - now + 999) / 1000) + "s"));
            return;
        }
        int range = Math.max(1, plugin.getConfig().getInt("modes.unstable.range", 48));
        Block target = player.getTargetBlockExact(range);
        if (target == null) {
            player.sendMessage(color("&cLook at a block within range first."));
            return;
        }
        Location strike = target.getLocation().add(0.5, 1.0, 0.5);
        player.getWorld().strikeLightningEffect(strike);
        double damage = Math.max(0, plugin.getConfig().getDouble("modes.unstable.damage", 8.0));
        for (Entity entity : player.getWorld().getNearbyEntities(strike, 4, 4, 4)) {
            if (entity instanceof LivingEntity living && entity != player) {
                living.damage(damage, player);
            }
        }
        int cooldown = Math.max(1, plugin.getConfig().getInt("modes.unstable.cooldown-seconds", 30));
        unstableCooldowns.put(player.getUniqueId(), now + cooldown * 1000L);
        player.sendMessage(color("&5Orbital strike deployed."));
    }

    private void giveGlitch(Player player, int id) {
        ItemStack token = item("AMETHYST_SHARD");
        if (token == null) {
            return;
        }
        ItemMeta meta = token.getItemMeta();
        if (meta == null) {
            return;
        }
        meta.setDisplayName(color("&d&lGlitch #" + id));
        meta.setLore(List.of(color("&7Right-click to fire this glitch."), color("&8Earned from a player kill")));
        meta.getPersistentDataContainer().set(glitchKey, PersistentDataType.INTEGER, id);
        token.setItemMeta(meta);
        Map<Integer, ItemStack> overflow = player.getInventory().addItem(token);
        overflow.values().forEach(stack -> player.getWorld().dropItemNaturally(player.getLocation(), stack));
        player.sendMessage(color("&dYou earned &fGlitch #" + id + "&d."));
    }

    private void useGlitch(Player player, int id) {
        if (id < 1 || id > GLITCH_EFFECTS.length) {
            return;
        }
        consumeMainHand(player);
        int duration = Math.max(1, plugin.getConfig().getInt("modes.glitch.effects-duration-seconds", 10)) * 20;
        applyEffect(player, GLITCH_EFFECTS[id - 1], duration, 1);
        player.sendMessage(color("&dGlitch #" + id + " fired: &f" + title(GLITCH_EFFECTS[id - 1].toLowerCase(Locale.ROOT))));
    }

    private void consumeMainHand(Player player) {
        ItemStack held = player.getInventory().getItemInMainHand();
        if (held.getAmount() <= 1) {
            player.getInventory().setItemInMainHand(item("AIR"));
        } else {
            held.setAmount(held.getAmount() - 1);
        }
    }

    private boolean isUnstableRod(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return false;
        }
        return item.getItemMeta().getPersistentDataContainer().has(rodKey, PersistentDataType.BYTE);
    }

    private boolean isGlitch(ItemStack item) {
        return glitchId(item) != null;
    }

    private Integer glitchId(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return null;
        }
        return item.getItemMeta().getPersistentDataContainer().get(glitchKey, PersistentDataType.INTEGER);
    }

    private void applyEffect(Player player, String effect, int duration, int amplifier) {
        XPotion.matchXPotion(effect).map(potion -> potion.buildPotionEffect(duration, Math.max(0, amplifier)))
                .ifPresent(player::addPotionEffect);
    }

    private ItemStack item(String material) {
        return XMaterial.matchXMaterial(material).map(XMaterial::parseItem).orElse(null);
    }

    private boolean isRightClick(Action action) {
        return action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK;
    }

    private String title(String value) {
        String normalized = value.toLowerCase(Locale.ROOT).replace('_', ' ');
        StringBuilder result = new StringBuilder();
        for (String word : normalized.split(" ")) {
            if (!word.isEmpty()) {
                if (!result.isEmpty()) {
                    result.append(' ');
                }
                result.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
            }
        }
        return result.toString();
    }

    private String color(String message) {
        return ChatColor.translateAlternateColorCodes('&', message);
    }
}