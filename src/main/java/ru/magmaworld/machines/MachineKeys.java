package ru.magmaworld.machines;

import org.bukkit.NamespacedKey;
import org.bukkit.plugin.java.JavaPlugin;

public final class MachineKeys {

    public final NamespacedKey machineType;
    public final NamespacedKey damagerSword;
    public final NamespacedKey damagerXp;
    public final NamespacedKey loaderRemainingSec;
    public final NamespacedKey loaderOverheated;
    public final NamespacedKey loaderWater;
    public final NamespacedKey loaderEnabled;

    public MachineKeys(JavaPlugin plugin) {
        this.machineType = new NamespacedKey(plugin, "machine_type");
        this.damagerSword = new NamespacedKey(plugin, "damager_sword");
        this.damagerXp = new NamespacedKey(plugin, "damager_xp");
        this.loaderRemainingSec = new NamespacedKey(plugin, "loader_remaining_sec");
        this.loaderOverheated = new NamespacedKey(plugin, "loader_overheated");
        this.loaderWater = new NamespacedKey(plugin, "loader_water");
        this.loaderEnabled = new NamespacedKey(plugin, "loader_enabled");
    }
}
