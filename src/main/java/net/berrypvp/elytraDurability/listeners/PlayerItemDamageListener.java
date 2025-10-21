package net.berrypvp.elytraDurability.listeners;

import net.berrypvp.elytraDurability.DamageCalc;
import net.berrypvp.elytraDurability.ElytraDurabilityFix;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;

public class PlayerItemDamageListener implements Listener {
    private final ElytraDurabilityFix plugin;

    public PlayerItemDamageListener(ElytraDurabilityFix plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerItemDamage(PlayerItemDamageEvent event) {
        String worldName = event.getPlayer().getWorld().getName();
        List<String> disabledWorlds = plugin.getConfig().getStringList("worlds");
        if (!disabledWorlds.contains(worldName)) {
            return;
        }
        ItemStack item = event.getItem();
        // Damage calculation for elytra is handled in the main class
        boolean isElytra = item.getType() == Material.ELYTRA;
        if (isElytra && plugin.getConfig().getBoolean("elytra-durability-fix")) {
            event.setCancelled(true);
            return;
        }

        if (!plugin.getConfig().getBoolean("unbreaking-rng-removal")) return;

        int originalDamage = event.getOriginalDamage();
        if (originalDamage <= 0) return;

        if (!Tag.ITEMS_ENCHANTABLE_ARMOR.isTagged(item.getType()) && !isElytra) return;

        int level = item.getEnchantmentLevel(Enchantment.UNBREAKING);
        if (level <= 0) return;

        Integer maxDurability = (int) item.getType().getMaxDurability();

        int currentRawDamage = item.getDurability();
        int currentRawDurability = maxDurability - currentRawDamage;
        double damage = isElytra ? DamageCalc.calculateToolDamage(originalDamage, level) : DamageCalc.calculateArmorDamage(originalDamage, level);
        double currentDurability = DamageCalc.getCurrentDurability(item, maxDurability);
        double newDurability = currentDurability - damage;

        if (newDurability < 1E-7) {
            event.setDamage(maxDurability);
        } else {
            event.setDamage(currentRawDurability - (int) Math.ceil(newDurability));
            item.editMeta(meta -> {
                PersistentDataContainer pdc = meta.getPersistentDataContainer();
                pdc.set(ElytraDurabilityFix.DURABILITY_KEY, PersistentDataType.DOUBLE, newDurability);
            });
        }
    }
}