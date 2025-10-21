package net.berrypvp.elytraDurability;

import net.berrypvp.elytraDurability.listeners.PlayerItemDamageListener;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

public class ElytraDurabilityFix extends JavaPlugin {
    public static final NamespacedKey DURABILITY_KEY = new NamespacedKey("consistentdurability", "durability");
    private static final double ELYTRA_DAMAGE_PER_TICK = 0.05D;
    private static final double ELYTRA_MINIMUM_DURABILITY = 1D;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        if (getConfig().getBoolean("elytra-durability-fix")) {
            scheduleElytraTimer();
        }

        PluginManager pm = getServer().getPluginManager();
        pm.registerEvents(new PlayerItemDamageListener(this), this);
    }

    private void scheduleElytraTimer() {

        List<String> disabledWorlds = getConfig().getStringList("worlds");
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {

                if (!disabledWorlds.contains(player.getWorld().getName())) continue;

                if (!player.isGliding()) continue;
                if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR) continue;

                ItemStack item = player.getEquipment().getItem(EquipmentSlot.CHEST);
                if (item.getType() != Material.ELYTRA) continue;
                if (item.getItemMeta().isUnbreakable()) continue;

                Integer maxDurability = (int) item.getType().getMaxDurability();

                double currentDurability = DamageCalc.getCurrentDurability(item, maxDurability);
                if (currentDurability <= ELYTRA_MINIMUM_DURABILITY) continue;

                int unbreakingLevel = item.getEnchantmentLevel(Enchantment.UNBREAKING);
                double damage = DamageCalc.calculateToolDamage(ELYTRA_DAMAGE_PER_TICK, unbreakingLevel);
                double newDurability = currentDurability - damage;

                short damageValue = (short) (maxDurability - (int) Math.ceil(newDurability));
                item.setDurability(damageValue);
                item.editMeta(meta -> {
                    PersistentDataContainer pdc = meta.getPersistentDataContainer();
                    pdc.set(DURABILITY_KEY, PersistentDataType.DOUBLE, newDurability);
                });
            }
        }, 1L, 1L);
    }
}