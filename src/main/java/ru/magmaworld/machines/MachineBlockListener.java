package ru.magmaworld.machines;

import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.Base64;
import java.util.Iterator;
import java.util.List;

public final class MachineBlockListener implements Listener {

    private final MachineKeys keys;
    private final ItemFactory itemFactory;
    private final MachineManager manager;

    public MachineBlockListener(MachineKeys keys, ItemFactory itemFactory, MachineManager manager) {
        this.keys = keys;
        this.itemFactory = itemFactory;
        this.manager = manager;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        ItemStack item = event.getItemInHand();
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;

        var pdc = meta.getPersistentDataContainer();
        String typeStr = pdc.get(keys.machineType, PersistentDataType.STRING);
        if (typeStr == null) return;

        Location loc = event.getBlockPlaced().getLocation();
        if ("damager".equals(typeStr)) {
            MachineData data = new MachineData(MachineData.Type.DAMAGER, loc);
            int xp = pdc.getOrDefault(keys.damagerXp, PersistentDataType.INTEGER, 0);
            data.setXp(xp);

            String swordB64 = pdc.get(keys.damagerSword, PersistentDataType.STRING);
            if (swordB64 != null && !swordB64.isEmpty()) {
                data.setSword(ItemStack.deserializeBytes(Base64.getDecoder().decode(swordB64)));
            }
            manager.add(data);
            manager.save();
        } else if ("chunkloader".equals(typeStr)) {
            MachineData data = new MachineData(MachineData.Type.CHUNKLOADER, loc);
            int remaining = pdc.getOrDefault(keys.loaderRemainingSec, PersistentDataType.INTEGER, ItemFactory.LOADER_MAX_SECONDS);
            boolean overheated = pdc.getOrDefault(keys.loaderOverheated, PersistentDataType.BYTE, (byte) 0) == 1;
            int water = pdc.getOrDefault(keys.loaderWater, PersistentDataType.INTEGER, 0);
            boolean enabled = pdc.getOrDefault(keys.loaderEnabled, PersistentDataType.BYTE, (byte) 0) == 1;

            if (enabled && !overheated && manager.hasActiveLoaderInChunk(loc)) {
                enabled = false;
                event.getPlayer().sendMessage("В этом чанке уже есть активный прогрузчик. Новый поставлен выключенным.");
            }

            data.setRemainingSec(remaining);
            data.setOverheated(overheated);
            data.setWater(water);
            data.setEnabled(enabled);
            manager.add(data);
            manager.save();
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Location loc = event.getBlock().getLocation();
        MachineData data = manager.remove(loc);
        if (data == null) return;

        event.setDropItems(false);
        dropMachineItem(loc, data);
        manager.save();
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        handleExplosion(event.blockList());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        handleExplosion(event.blockList());
    }

    private void handleExplosion(List<Block> blocks) {
        boolean changed = false;
        Iterator<Block> it = blocks.iterator();
        while (it.hasNext()) {
            Block block = it.next();
            MachineData data = manager.remove(block.getLocation());
            if (data != null) {
                it.remove();
                block.setType(org.bukkit.Material.AIR);
                dropMachineItem(block.getLocation(), data);
                changed = true;
            }
        }
        if (changed) {
            manager.save();
        }
    }

    private void dropMachineItem(Location loc, MachineData data) {
        ItemStack drop;
        if (data.getType() == MachineData.Type.DAMAGER) {
            drop = itemFactory.createDamager(data.getSword(), data.getXp());
        } else {
            drop = itemFactory.createChunkLoader(
                    data.getRemainingSec(),
                    data.isOverheated(),
                    data.getWater(),
                    data.isEnabled()
            );
        }
        loc.getWorld().dropItemNaturally(loc.clone().add(0.5, 0.5, 0.5), drop);
    }
}
