package ru.magmaworld.machines;

import org.bukkit.plugin.java.JavaPlugin;

public final class MagmaWorldMachinesPlugin extends JavaPlugin {

    @Override
    public void onEnable() {
        getLogger().info("MagmaWorldMachines включен.");
    }

    @Override
    public void onDisable() {
        getLogger().info("MagmaWorldMachines выключен.");
    }
}
