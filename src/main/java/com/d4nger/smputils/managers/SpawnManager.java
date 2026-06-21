package com.d4nger.smputils.managers;

import com.d4nger.smputils.SMPUtils;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.logging.Level;

public final class SpawnManager {

    private final SMPUtils plugin;
    private final File dataFile;
    private FileConfiguration dataConfig;
    private Location spawnLocation;

    public SpawnManager(SMPUtils plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "spawn.yml");
        load();
    }

    private void load() {
        if (!dataFile.exists()) {
            try {
                dataFile.getParentFile().mkdirs();
                dataFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().log(Level.SEVERE, "Could not create spawn.yml", e);
            }
        }
        dataConfig = YamlConfiguration.loadConfiguration(dataFile);
        loadSpawnLocation();
    }

    private void loadSpawnLocation() {
        if (dataConfig.contains("spawn")) {
            String worldName = dataConfig.getString("spawn.world");
            if (worldName != null && Bukkit.getWorld(worldName) != null) {
                double x = dataConfig.getDouble("spawn.x");
                double y = dataConfig.getDouble("spawn.y");
                double z = dataConfig.getDouble("spawn.z");
                float yaw = (float) dataConfig.getDouble("spawn.yaw");
                float pitch = (float) dataConfig.getDouble("spawn.pitch");
                spawnLocation = new Location(Bukkit.getWorld(worldName), x, y, z, yaw, pitch);
            }
        }
    }

    public void setSpawn(Location location) {
        this.spawnLocation = location.clone();
        dataConfig.set("spawn.world", location.getWorld().getName());
        dataConfig.set("spawn.x", location.getX());
        dataConfig.set("spawn.y", location.getY());
        dataConfig.set("spawn.z", location.getZ());
        dataConfig.set("spawn.yaw", location.getYaw());
        dataConfig.set("spawn.pitch", location.getPitch());
        save();
    }

    public Location getSpawn() {
        return spawnLocation;
    }

    public boolean hasSpawn() {
        return spawnLocation != null;
    }

    public void save() {
        try {
            dataConfig.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not save spawn.yml", e);
        }
    }

    public void reload() {
        load();
    }
}