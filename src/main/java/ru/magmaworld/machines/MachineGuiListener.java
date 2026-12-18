package ru.magmaworld.machines;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class MachineGuiListener implements Listener {

    private static final int SLOT_SWORD = 11;
    private static final int SLOT_INFO = 13;
    private static final int SLOT_XP = 15;
    private static final int SLOT_TOGGLE = 11;
    private static final int SLOT_WATER = 15;

    private final MachineManager manager;
    private final Map<UUID, Location> openMachines = new ConcurrentHashMap<>();

    public MachineGuiListener(MachineManager manager) {
        this.manager = manager;
    }

    private static Component text(String s, NamedTextColor color) {
        return Component.text(s, color).decoration(TextDecoration.ITALIC, false);
    }

    private static ItemStack glass(Material mat, String name, NamedTextColor color) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(text(name, color));
        item.setItemMeta(meta);
        return item;
    }

    public void openDamagerGui(Player player, MachineData data) {
        Inventory inv = Bukkit.createInventory(new MachineHolder(data.toLocation()), 27, text("Дамагер", NamedTextColor.GOLD));
        fillBorder(inv);

        ItemStack sword = data.getSword();
        if (sword != null && !sword.getType().isAir()) {
            inv.setItem(SLOT_SWORD, sword.clone());
        } else {
            inv.setItem(SLOT_SWORD, glass(Material.GRAY_STAINED_GLASS_PANE, "Положите меч сюда", NamedTextColor.YELLOW));
        }

        boolean active = sword != null && sword.getType().name().endsWith("_SWORD");
        ItemStack info = new ItemStack(Material.BOOK);
        ItemMeta im = info.getItemMeta();
        im.displayName(text("Состояние", NamedTextColor.WHITE));
        im.lore(List.of(
                text("Статус: " + (active ? "Работает" : "Нужен меч"), active ? NamedTextColor.GREEN : NamedTextColor.RED),
                text("Удар: каждые 3 сек.", NamedTextColor.GRAY),
                text("Цели: все мобы (игроков не бьет)", NamedTextColor.GRAY)
        ));
        info.setItemMeta(im);
        inv.setItem(SLOT_INFO, info);

        ItemStack xpBtn = new ItemStack(Material.EXPERIENCE_BOTTLE);
        ItemMeta xm = xpBtn.getItemMeta();
        xm.displayName(text("Опыт: " + data.getXp() + " / " + ItemFactory.MAX_DAMAGER_XP, NamedTextColor.GREEN));
        xm.lore(List.of(text("Нажмите, чтобы забрать в шкалу", NamedTextColor.GRAY)));
        xpBtn.setItemMeta(xm);
        inv.setItem(SLOT_XP, xpBtn);

        openMachines.put(player.getUniqueId(), data.toLocation());
        player.openInventory(inv);
    }

    public void openLoaderGui(Player player, MachineData data) {
        Inventory inv = Bukkit.createInventory(new MachineHolder(data.toLocation()), 27, text("Прогрузчик чанков", NamedTextColor.AQUA));
        fillBorder(inv);

        String status = data.isOverheated() ? "Перегрет" : (data.isEnabled() ? "Включен" : "Выключен");
        int sec = data.getRemainingSec();
        ItemStack info = new ItemStack(Material.COMPASS);
        ItemMeta im = info.getItemMeta();
        im.displayName(text("Статус: " + status, data.isOverheated() ? NamedTextColor.RED : NamedTextColor.AQUA));
        im.lore(List.of(
                text("Радиус: 1x1 чанк (16x16)", NamedTextColor.GRAY),
                text("До перегрева: " + (sec / 3600) + " ч. " + ((sec % 3600) / 60) + " мин.", NamedTextColor.YELLOW)
        ));
        info.setItemMeta(im);
        inv.setItem(SLOT_INFO, info);

        ItemStack toggle = new ItemStack(data.isEnabled() ? Material.LIME_DYE : Material.GRAY_DYE);
        ItemMeta tm = toggle.getItemMeta();
        tm.displayName(text(data.isEnabled() ? "Выключить" : "Включить", NamedTextColor.WHITE));
        tm.lore(List.of(text(data.isOverheated() ? "Недоступно: перегрет" : "Нажмите для переключения", NamedTextColor.GRAY)));
        toggle.setItemMeta(tm);
        inv.setItem(SLOT_TOGGLE, toggle);

        ItemStack water = new ItemStack(Material.WATER_BUCKET);
        ItemMeta wm = water.getItemMeta();
        wm.displayName(text("Охлаждение: " + data.getWater() + " / " + ItemFactory.LOADER_REQUIRED_WATER, NamedTextColor.BLUE));
        wm.lore(List.of(text("Держите ведро воды и нажмите", NamedTextColor.GRAY)));
        water.setItemMeta(wm);
        inv.setItem(SLOT_WATER, water);

        openMachines.put(player.getUniqueId(), data.toLocation());
        player.openInventory(inv);
    }

    private void fillBorder(Inventory inv) {
        ItemStack pane = glass(Material.BLACK_STAINED_GLASS_PANE, " ", NamedTextColor.DARK_GRAY);
        for (int i = 0; i < inv.getSize(); i++) {
            inv.setItem(i, pane);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getClickedBlock() == null) return;
        MachineData data = manager.get(event.getClickedBlock().getLocation());
        if (data == null) return;

        event.setCancelled(true);
        Player player = event.getPlayer();
        if (data.getType() == MachineData.Type.DAMAGER) {
            openDamagerGui(player, data);
        } else {
            openLoaderGui(player, data);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof MachineHolder holder)) return;
        if (!(event.getWhoClicked() instanceof Player player)) return;

        MachineData data = manager.get(holder.location());
        if (data == null) {
            event.setCancelled(true);
            player.closeInventory();
            return;
        }

        int raw = event.getRawSlot();
        if (raw >= 27) {
            // Клик в инвентаре игрока: для дамагера разрешаем перетащить меч в слот 11
            if (data.getType() != MachineData.Type.DAMAGER) {
                event.setCancelled(true);
            }
            return;
        }

        event.setCancelled(true);

        if (data.getType() == MachineData.Type.DAMAGER) {
            if (raw == SLOT_SWORD) {
                ItemStack cursor = event.getCursor();
                ItemStack current = data.getSword();
                if (cursor != null && cursor.getType().name().endsWith("_SWORD")) {
                    data.setSword(cursor.clone());
                    player.setItemOnCursor(current != null && !current.getType().isAir() ? current : null);
                    manager.save();
                    openDamagerGui(player, data);
                } else if ((cursor == null || cursor.getType().isAir()) && current != null && !current.getType().isAir()) {
                    data.setSword(null);
                    player.setItemOnCursor(current);
                    manager.save();
                    openDamagerGui(player, data);
                }
            } else if (raw == SLOT_XP && data.getXp() > 0) {
                int xp = data.getXp();
                player.giveExp(xp);
                data.setXp(0);
                manager.save();
                openDamagerGui(player, data);
            }
        } else {
            if (raw == SLOT_TOGGLE) {
                if (data.isOverheated()) {
                    player.sendMessage("Прогрузчик перегрет. Залейте 5 ведер воды.");
                    return;
                }
                if (!data.isEnabled() && manager.hasActiveLoaderInChunk(data.toLocation())) {
                    player.sendMessage("В этом чанке уже работает прогрузчик.");
                    return;
                }
                data.setEnabled(!data.isEnabled());
                manager.save();
                openLoaderGui(player, data);
            } else if (raw == SLOT_WATER) {
                if (!data.isOverheated() && data.getWater() == 0) return;
                ItemStack hand = player.getInventory().getItemInMainHand();
                if (hand.getType() != Material.WATER_BUCKET) {
                    player.sendMessage("Возьмите ведро воды в основную руку.");
                    return;
                }
                hand.setType(Material.BUCKET);
                int water = data.getWater() + 1;
                if (water >= ItemFactory.LOADER_REQUIRED_WATER) {
                    data.setWater(0);
                    data.setOverheated(false);
                    data.setRemainingSec(ItemFactory.LOADER_MAX_SECONDS);
                } else {
                    data.setWater(water);
                }
                manager.save();
                openLoaderGui(player, data);
            }
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        openMachines.remove(event.getPlayer().getUniqueId());
    }

    public void closeGuiAt(Location loc) {
        String targetKey = MachineData.keyOf(loc);
        for (Map.Entry<UUID, Location> entry : openMachines.entrySet()) {
            if (entry.getValue() != null && MachineData.keyOf(entry.getValue()).equals(targetKey)) {
                Player p = Bukkit.getPlayer(entry.getKey());
                if (p != null) {
                    p.closeInventory();
                }
            }
        }
    }

    private record MachineHolder(Location location) implements InventoryHolder {
        @Override
        public Inventory getInventory() {
            return null;
        }
    }
  }
      
