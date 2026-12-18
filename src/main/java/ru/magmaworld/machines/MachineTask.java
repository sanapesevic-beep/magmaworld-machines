package ru.magmaworld.machines;

import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.plugin.java.JavaPlugin;

public final class MachineTask implements Runnable {

    private final JavaPlugin plugin;
    private final MachineManager manager;
    private long tickSeconds = 0;

    public MachineTask(JavaPlugin plugin, MachineManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    @Override
    public void run() {
        tickSeconds++;
        boolean damagerTick = (tickSeconds % 3 == 0);
        boolean dirty = false;

        for (MachineData data : manager.getAll()) {
            Location loc = data.toLocation();
            if (loc == null || loc.getWorld() == null) continue;
            World world = loc.getWorld();

            if (data.getType() == MachineData.Type.CHUNKLOADER) {
                int cx = loc.getBlockX() >> 4;
                int cz = loc.getBlockZ() >> 4;
                Chunk chunk = world.getChunkAt(cx, cz);

                if (data.isEnabled() && !data.isOverheated()) {
                    if (!chunk.isForceLoaded()) {
                        chunk.setForceLoaded(true);
                    }
                    chunk.addPluginChunkTicket(plugin);

                    int rem = data.getRemainingSec() - 1;
                    if (rem <= 0) {
                        data.setRemainingSec(0);
                        data.setOverheated(true);
                        data.setEnabled(false);
                        chunk.removePluginChunkTicket(plugin);
                        chunk.setForceLoaded(false);
                    } else {
                        data.setRemainingSec(rem);
                    }
                    dirty = true;
                } else {
                    chunk.removePluginChunkTicket(plugin);
                    if (chunk.isForceLoaded()) {
                        chunk.setForceLoaded(false);
                    }
                }
            } else if (data.getType() == MachineData.Type.DAMAGER && damagerTick) {
                int cx = loc.getBlockX() >> 4;
                int cz = loc.getBlockZ() >> 4;
                if (!world.isChunkLoaded(cx, cz)) continue;

                ItemStack sword = data.getSword();
                if (sword == null || sword.getType().isAir()) continue;

                double baseDamage = 9.0;
                int sharpness = sword.getEnchantmentLevel(Enchantment.SHARPNESS);
                double damage = baseDamage + (sharpness > 0 ? 1.25 * sharpness : 0.0);

                int lootLevel = sword.getEnchantmentLevel(Enchantment.LOOTING);
                int xpGain = 0;

                Location center = loc.clone().add(0.5, 0.5, 0.5);
                for (Entity entity : world.getNearbyEntities(center, 5.0, 4.0, 5.0)) {
                    if (!(entity instanceof LivingEntity living) || entity instanceof Player) continue;
                    if (living.isDead() || !living.isValid()) continue;

                    double hpBefore = living.getHealth();
                    living.setNoDamageTicks(0);
                    living.damage(damage);

                    if (living.isDead() || living.getHealth() <= 0.0) {
                        xpGain += 6 + lootLevel * 2;
                    } else if (living.getHealth() < hpBefore) {
                        xpGain += 1;
                    }
                }

                if (xpGain > 0) {
                    int currentXp = data.getXp();
                    int space = ItemFactory.MAX_DAMAGER_XP - currentXp;
                    int added = Math.min(space, xpGain);
                    if (added > 0) {
                        data.setXp(currentXp + added);
                        dirty = true;
                    }

                    if (sword.getEnchantmentLevel(Enchantment.MENDING) > 0 && sword.getItemMeta() instanceof Damageable dmgMeta) {
                        int dmg = dmgMeta.getDamage();
                        if (dmg > 0) {
                            dmgMeta.setDamage(Math.max(0, dmg - Math.max(1, xpGain / 2)));
                            sword.setItemMeta(dmgMeta);
                            data.setSword(sword);
                            dirty = true;
                        }
                    }
                }
            }
        }

        if (dirty && tickSeconds % 10 == 0) {
            manager.save();
        }
    }
}
