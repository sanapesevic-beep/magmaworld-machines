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
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitRunnable;

public final class MachineTask extends BukkitRunnable {

    private final MagmaWorldMachinesPlugin plugin;
    private final MachineManager manager;
    private int tickCounter = 0;

    public MachineTask(MagmaWorldMachinesPlugin plugin, MachineManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    @Override
    public void run() {
        tickCounter++;
        boolean attackTick = (tickCounter % 3 == 0);

        for (MachineData data : manager.getAll()) {
            Location loc = data.toLocation();
            if (loc == null) continue;
            World world = loc.getWorld();
            if (world == null) continue;

            int chunkX = loc.getBlockX() >> 4;
            int chunkZ = loc.getBlockZ() >> 4;
            Chunk chunk = world.getChunkAt(chunkX, chunkZ);

            if (data.getType() == MachineData.Type.CHUNKLOADER) {
                handleChunkLoader(data, world, chunkX, chunkZ);
            } else if (data.getType() == MachineData.Type.DAMAGER && attackTick) {
                if (chunk.isLoaded()) {
                    handleDamager(data, loc, world);
                }
            }
        }
    }

    private void handleChunkLoader(MachineData data, World world, int chunkX, int chunkZ) {
        if (data.isOverheated() || !data.isEnabled()) {
            world.removePluginChunkTicket(chunkX, chunkZ, plugin);
            return;
        }

        int remaining = data.getRemainingSec() - 1;
        if (remaining <= 0) {
            data.setRemainingSec(0);
            data.setOverheated(true);
            data.setEnabled(false);
            world.removePluginChunkTicket(chunkX, chunkZ, plugin);
            return;
        }

        data.setRemainingSec(remaining);
        world.addPluginChunkTicket(chunkX, chunkZ, plugin);
    }

    private void handleDamager(MachineData data, Location loc, World world) {
        ItemStack sword = data.getSword();
        if (sword == null || sword.getType().isAir() || !sword.getType().name().endsWith("_SWORD")) {
            return;
        }

        Location center = loc.clone().add(0.5, 0.5, 0.5);
        double baseDamage = getBaseSwordDamage(sword);
        int sharpness = sword.getEnchantmentLevel(Enchantment.SHARPNESS);
        double damage = baseDamage + (sharpness > 0 ? 0.5 * sharpness + 0.5 : 0.0);

        int looting = sword.getEnchantmentLevel(Enchantment.LOOTING);
        int fireAspect = sword.getEnchantmentLevel(Enchantment.FIRE_ASPECT);
        boolean hasMending = sword.getEnchantmentLevel(Enchantment.MENDING) > 0;

        int hitCount = 0;
        for (Entity entity : world.getNearbyEntities(center, 3.5, 2.5, 3.5)) {
            if (!(entity instanceof LivingEntity living) || entity instanceof Player) {
                continue;
            }
            if (living.isDead() || !living.isValid()) {
                continue;
            }

            if (fireAspect > 0) {
                living.setFireTicks(Math.max(living.getFireTicks(), fireAspect * 80));
            }

            living.damage(damage);
            hitCount++;

            if (living.isDead()) {
                int xpGain = Math.max(5, 5 + looting * 3);
                sword = applyXpAndMending(sword, xpGain, hasMending, data);
            }
        }

        if (hitCount > 0) {
            sword = applyDurabilityLoss(sword, hitCount);
            data.setSword(sword);
        }
    }

    private double getBaseSwordDamage(ItemStack sword) {
        return switch (sword.getType()) {
            case WOODEN_SWORD, GOLDEN_SWORD -> 4.0;
            case STONE_SWORD -> 5.0;
            case IRON_SWORD -> 6.0;
            case DIAMOND_SWORD -> 7.0;
            case NETHERITE_SWORD -> 8.0;
            default -> 4.0;
        };
    }

    private ItemStack applyXpAndMending(ItemStack sword, int xpGain, boolean hasMending, MachineData data) {
        int remainingXp = xpGain;
        if (hasMending && sword.getItemMeta() instanceof Damageable dmgMeta && dmgMeta.getDamage() > 0) {
            int repairAmount = Math.min(dmgMeta.getDamage(), remainingXp * 2);
            dmgMeta.setDamage(Math.max(0, dmgMeta.getDamage() - repairAmount));
            sword.setItemMeta(dmgMeta);
            remainingXp = Math.max(0, remainingXp - (repairAmount + 1) / 2);
        }
        data.setXp(data.getXp() + remainingXp);
        return sword;
    }

    private ItemStack applyDurabilityLoss(ItemStack sword, int hits) {
        ItemMeta meta = sword.getItemMeta();
        if (!(meta instanceof Damageable dmgMeta)) {
            return sword;
        }
        int unbreaking = sword.getEnchantmentLevel(Enchantment.UNBREAKING);
        int lost = 0;
        for (int i = 0; i < hits; i++) {
            if (unbreaking == 0 || Math.random() < (1.0 / (unbreaking + 1))) {
                lost++;
            }
        }
        int maxDurability = sword.getType().getMaxDurability();
        int nextDamage = dmgMeta.getDamage() + lost;
        if (nextDamage >= maxDurability) {
            return null;
        }
        dmgMeta.setDamage(nextDamage);
        sword.setItemMeta(dmgMeta);
        return sword;
    }
              }
                  
