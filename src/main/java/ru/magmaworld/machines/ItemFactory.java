package ru.magmaworld.machines;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

public final class ItemFactory {

    public static final int MAX_DAMAGER_XP = 10_000;
    public static final int LOADER_MAX_SECONDS = 6 * 60 * 60;
    public static final int LOADER_REQUIRED_WATER = 5;

    private final MachineKeys keys;

    public ItemFactory(MachineKeys keys) {
        this.keys = keys;
    }

    private static Component plain(String text, NamedTextColor color) {
        return Component.text(text, color).decoration(TextDecoration.ITALIC, false);
    }

    public ItemStack createDamager(ItemStack sword, int xp) {
        ItemStack item = new ItemStack(Material.DISPENSER, 1);
        ItemMeta meta = item.getItemMeta();

        meta.displayName(plain("Дамагер", NamedTextColor.GOLD));
        meta.setMaxStackSize(1);

        var pdc = meta.getPersistentDataContainer();
        pdc.set(keys.machineType, PersistentDataType.STRING, "damager");
        pdc.set(keys.damagerXp, PersistentDataType.INTEGER, Math.max(0, Math.min(MAX_DAMAGER_XP, xp)));

        String swordName = "Пусто";
        if (sword != null && !sword.getType().isAir()) {
            byte[] bytes = sword.serializeAsBytes();
            pdc.set(keys.damagerSword, PersistentDataType.STRING, Base64.getEncoder().encodeToString(bytes));
            ItemMeta swordMeta = sword.getItemMeta();
            if (swordMeta != null && swordMeta.hasDisplayName()) {
                swordName = swordMeta.getDisplayName();
            } else {
                swordName = sword.getType().name();
            }
        }

        List<Component> lore = new ArrayList<>();
        lore.add(plain("Атакует всех мобов раз в 3 секунды.", NamedTextColor.GRAY));
        lore.add(plain("Не реагирует на игроков.", NamedTextColor.GRAY));
        lore.add(Component.empty());
        lore.add(plain("Содержимое:", NamedTextColor.WHITE));
        lore.add(plain("  Меч: " + swordName, NamedTextColor.YELLOW));
        lore.add(plain("  Опыт: " + xp + " / " + MAX_DAMAGER_XP, NamedTextColor.GREEN));
        lore.add(Component.empty());
        lore.add(plain("Поставьте блок, чтобы открыть меню.", NamedTextColor.GRAY));
        meta.lore(lore);

        item.setItemMeta(meta);
        return item;
    }

    public ItemStack createChunkLoader(int remainingSec, boolean overheated, int water, boolean enabled) {
        ItemStack item = new ItemStack(Material.LODESTONE, 1);
        ItemMeta meta = item.getItemMeta();

        meta.displayName(plain("Прогрузчик чанков", NamedTextColor.AQUA));
        meta.setMaxStackSize(1);

        var pdc = meta.getPersistentDataContainer();
        pdc.set(keys.machineType, PersistentDataType.STRING, "chunkloader");
        pdc.set(keys.loaderRemainingSec, PersistentDataType.INTEGER, Math.max(0, remainingSec));
        pdc.set(keys.loaderOverheated, PersistentDataType.BYTE, (byte) (overheated ? 1 : 0));
        pdc.set(keys.loaderWater, PersistentDataType.INTEGER, Math.max(0, water));
        pdc.set(keys.loaderEnabled, PersistentDataType.BYTE, (byte) (enabled ? 1 : 0));

        String status = overheated ? "Перегрет" : (enabled ? "Включен" : "Выключен");
        int hours = remainingSec / 3600;
        int minutes = (remainingSec % 3600) / 60;

        List<Component> lore = new ArrayList<>();
        lore.add(plain("Удерживает чанк загруженным для ферм и дамагеров.", NamedTextColor.GRAY));
        lore.add(plain("Радиус: 1x1 чанк", NamedTextColor.GRAY));
        lore.add(Component.empty());
        lore.add(plain("Состояние:", NamedTextColor.WHITE));
        lore.add(plain("  Статус: " + status, overheated ? NamedTextColor.RED : NamedTextColor.AQUA));
        lore.add(plain("  Осталось до перегрева: " + hours + " ч. " + minutes + " мин.", NamedTextColor.YELLOW));
        lore.add(plain("  Охлаждение: " + water + " / " + LOADER_REQUIRED_WATER + " ведер", NamedTextColor.BLUE));
        lore.add(Component.empty());
        lore.add(plain("Поставьте блок, чтобы открыть меню.", NamedTextColor.GRAY));
        meta.lore(lore);

        item.setItemMeta(meta);
        return item;
    }
}
