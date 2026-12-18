package ru.magmaworld.machines;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.inventory.ItemStack;

public final class MachineData {

    public enum Type {
        DAMAGER,
        CHUNKLOADER
    }

    private final Type type;
    private final String worldName;
    private final int x;
    private final int y;
    private final int z;

    // Дамагер
    private ItemStack sword;
    private int xp;

    // Прогрузчик чанков
    private int remainingSec;
    private boolean overheated;
    private int water;
    private boolean enabled;

    public MachineData(Type type, Location loc) {
        this.type = type;
        this.worldName = loc.getWorld().getName();
        this.x = loc.getBlockX();
        this.y = loc.getBlockY();
        this.z = loc.getBlockZ();
    }

    public Type getType() { return type; }
    public String getWorldName() { return worldName; }
    public int getX() { return x; }
    public int getY() { return y; }
    public int getZ() { return z; }

    public Location toLocation() {
        World world = Bukkit.getWorld(worldName);
        if (world == null) return null;
        return new Location(world, x, y, z);
    }

    public String getKey() {
        return worldName + ":" + x + ":" + y + ":" + z;
    }

    public static String keyOf(Location loc) {
        return loc.getWorld().getName() + ":" + loc.getBlockX() + ":" + loc.getBlockY() + ":" + loc.getBlockZ();
    }

    public ItemStack getSword() { return sword; }
    public void setSword(ItemStack sword) { this.sword = sword; }

    public int getXp() { return xp; }
    public void setXp(int xp) { this.xp = Math.max(0, Math.min(ItemFactory.MAX_DAMAGER_XP, xp)); }

    public int getRemainingSec() { return remainingSec; }
    public void setRemainingSec(int remainingSec) { this.remainingSec = Math.max(0, remainingSec); }

    public boolean isOverheated() { return overheated; }
    public void setOverheated(boolean overheated) { this.overheated = overheated; }

    public int getWater() { return water; }
    public void setWater(int water) { this.water = Math.max(0, Math.min(ItemFactory.LOADER_REQUIRED_WATER, water)); }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
}
