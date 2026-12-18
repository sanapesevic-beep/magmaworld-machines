package ru.magmaworld.machines;

import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.Base64;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class MachineManager {

    private final JavaPlugin plugin;
    private final File file;
    private final Map<String, MachineData> machines = new ConcurrentHashMap<>();

    public MachineManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "machines.yml");
    }

    public void add(MachineData data) {
        machines.put(data.getKey(), data);
    }

    public MachineData get(Location loc) {
        if (loc == null || loc.getWorld() == null) return null;
        return machines.get(MachineData.keyOf(loc));
    }

    public MachineData remove(Location loc) {
        if (loc == null || loc.getWorld() == null) return null;
        return machines.remove(MachineData.keyOf(loc));
    }

    public Collection<MachineData> getAll() {
        return machines.values();
    }

    public boolean hasActiveLoaderInChunk(Location loc) {
        String world = loc.getWorld().getName();
        int chunkX = loc.getBlockX() >> 4;
        int chunkZ = loc.getBlockZ() >> 4;
        for (MachineData data : machines.values()) {
            if (data.getType() == MachineData.Type.CHUNKLOADER
                    && data.isEnabled()
                    && !data.isOverheated()
                    && data.getWorldName().equals(world)
                    && (data.getX() >> 4) == chunkX
                    && (data.getZ() >> 4) == chunkZ) {
                return true;
            }
        }
        return false;
    }

    public void load() {
        machines.clear();
        if (!file.exists()) return;

        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection section = cfg.getConfigurationSection("machines");
        if (section == null) return;

        for (String key : section.getKeys(false)) {
            ConfigurationSection s = section.getConfigurationSection(key);
            if (s == null) continue;

            String typeStr = s.getString("type");
            String world = s.getString("world");
            int x = s.getInt("x");
            int y = s.getInt("y");
            int z = s.getInt("z");
            if (typeStr == null || world == null) continue;

            var bWorld = plugin.getServer().getWorld(world);
            if (bWorld == null) continue;

            MachineData.Type type = MachineData.Type.valueOf(typeStr);
            MachineData data = new MachineData(type, new Location(bWorld, x, y, z));

            if (type == MachineData.Type.DAMAGER) {
                data.setXp(s.getInt("xp", 0));
                String swordB64 = s.getString("sword");
                if (swordB64 != null && !swordB64.isEmpty()) {
                    byte[] bytes = Base64.getDecoder().decode(swordB64);
                    data.setSword(ItemStack.deserializeBytes(bytes));
                }
            } else {
                data.setRemainingSec(s.getInt("remaining_sec", ItemFactory.LOADER_MAX_SECONDS));
                data.setOverheated(s.getBoolean("overheated", false));
                data.setWater(s.getInt("water", 0));
                data.setEnabled(s.getBoolean("enabled", false));
            }
            machines.put(data.getKey(), data);
        }
    }

    public void save() {
        if (!plugin.getDataFolder().exists()) {
            plugin.getDataFolder().mkdirs();
        }
        YamlConfiguration cfg = new YamlConfiguration();
        for (MachineData data : machines.values()) {
            String path = "machines." + data.getKey().replace(":", "_");
            cfg.set(path + ".type", data.getType().name());
            cfg.set(path + ".world", data.getWorldName());
            cfg.set(path + ".x", data.getX());
            cfg.set(path + ".y", data.getY());
            cfg.set(path + ".z", data.getZ());

            if (data.getType() == MachineData.Type.DAMAGER) {
                cfg.set(path + ".xp", data.getXp());
                if (data.getSword() != null && !data.getSword().getType().isAir()) {
                    cfg.set(path + ".sword", Base64.getEncoder().encodeToString(data.getSword().serializeAsBytes()));
                }
            } else {
                cfg.set(path + ".remaining_sec", data.getRemainingSec());
                cfg.set(path + ".overheated", data.isOverheated());
                cfg.set(path + ".water", data.getWater());
                cfg.set(path + ".enabled", data.isEnabled());
            }
        }
        try {
            cfg.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Не удалось сохранить machines.yml: " + e.getMessage());
        }
    }
}
