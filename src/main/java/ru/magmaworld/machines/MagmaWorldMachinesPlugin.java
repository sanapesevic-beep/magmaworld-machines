package ru.magmaworld.machines;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;

public final class MagmaWorldMachinesPlugin extends JavaPlugin {

    private MachineKeys keys;
    private ItemFactory itemFactory;
    private MachineManager machineManager;
    private MachineGuiListener guiListener;
    private BukkitTask machineTask;

    @Override
    public void onEnable() {
        this.keys = new MachineKeys(this);
        this.itemFactory = new ItemFactory(keys);
        this.machineManager = new MachineManager(this);
        this.machineManager.load();

        this.guiListener = new MachineGuiListener(machineManager);

        getServer().getPluginManager().registerEvents(
                new MachineBlockListener(keys, itemFactory, machineManager), this
        );
        getServer().getPluginManager().registerEvents(
                this.guiListener, this
        );

        this.machineTask = Bukkit.getScheduler().runTaskTimer(
                this, new MachineTask(this, machineManager), 20L, 20L
        );

        getLogger().info("MagmaWorldMachines включен (таймер запущен).");
    }

    @Override
    public void onDisable() {
        if (this.machineTask != null) {
            this.machineTask.cancel();
        }
        if (this.machineManager != null) {
            this.machineManager.save();
        }
        getLogger().info("MagmaWorldMachines выключен.");
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!command.getName().equalsIgnoreCase("mwmachine")) {
            return false;
        }
        if (args.length < 3 || !args[0].equalsIgnoreCase("give")) {
            sender.sendMessage("Использование: /mwmachine give <игрок> <damager|chunkloader>");
            return true;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage("Игрок не найден.");
            return true;
        }
        switch (args[2].toLowerCase()) {
            case "damager" -> {
                target.getInventory().addItem(itemFactory.createDamager(null, 0));
                sender.sendMessage("Выдан Дамагер игроку " + target.getName());
            }
            case "chunkloader" -> {
                target.getInventory().addItem(itemFactory.createChunkLoader(
                        ItemFactory.LOADER_MAX_SECONDS, false, 0, false
                ));
                sender.sendMessage("Выдан Прогрузчик чанков игроку " + target.getName());
            }
            default -> sender.sendMessage("Неизвестный тип: " + args[2]);
        }
        return true;
    }
}
