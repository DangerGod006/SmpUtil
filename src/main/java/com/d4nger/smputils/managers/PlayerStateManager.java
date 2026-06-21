package com.d4nger.smputils.managers;

import com.d4nger.smputils.SMPUtils;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.io.BukkitObjectInputStream;
import org.bukkit.util.io.BukkitObjectOutputStream;
import org.yaml.snakeyaml.external.biz.base64Coder.Base64Coder;

import java.io.*;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Persists player inventory, armor, offhand, XP, and last location to YAML.
 * Survives server restarts.
 * Author: D4NGER
 */
public final class PlayerStateManager {

    private final SMPUtils plugin;
    private final File stateFile;
    private FileConfiguration stateConfig;

    public PlayerStateManager(SMPUtils plugin) {
        this.plugin = plugin;
        this.stateFile = new File(plugin.getDataFolder(), "player_states.yml");
        load();
    }

    private void load() {
        if (!stateFile.exists()) {
            try {
                stateFile.getParentFile().mkdirs();
                stateFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().log(Level.SEVERE, "Cannot create player_states.yml", e);
            }
        }
        stateConfig = YamlConfiguration.loadConfiguration(stateFile);
    }

    public void save() {
        try {
            stateConfig.save(stateFile);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Cannot save player_states.yml", e);
        }
    }

    /**
     * Save a player's full state including last location.
     */
    public void saveState(Player player) {
        String path = "states." + player.getUniqueId();

        stateConfig.set(path + ".name", player.getName());
        stateConfig.set(path + ".inventory", serializeItemStacks(player.getInventory().getContents()));
        stateConfig.set(path + ".armor", serializeItemStacks(player.getInventory().getArmorContents()));
        stateConfig.set(path + ".offhand", serializeItemStacks(new ItemStack[]{player.getInventory().getItemInOffHand()}));
        stateConfig.set(path + ".xp-level", player.getLevel());
        stateConfig.set(path + ".xp-progress", (double) player.getExp());

        // Save last location for teleport back
        Location loc = player.getLocation();
        stateConfig.set(path + ".last-location.world", loc.getWorld().getName());
        stateConfig.set(path + ".last-location.x", loc.getX());
        stateConfig.set(path + ".last-location.y", loc.getY());
        stateConfig.set(path + ".last-location.z", loc.getZ());
        stateConfig.set(path + ".last-location.yaw", (double) loc.getYaw());
        stateConfig.set(path + ".last-location.pitch", (double) loc.getPitch());

        save();
    }

    /**
     * Save only the last location (for spectators during event start).
     */
    public void saveLastLocation(Player player) {
        String path = "locations." + player.getUniqueId();
        Location loc = player.getLocation();

        stateConfig.set(path + ".name", player.getName());
        stateConfig.set(path + ".world", loc.getWorld().getName());
        stateConfig.set(path + ".x", loc.getX());
        stateConfig.set(path + ".y", loc.getY());
        stateConfig.set(path + ".z", loc.getZ());
        stateConfig.set(path + ".yaw", (double) loc.getYaw());
        stateConfig.set(path + ".pitch", (double) loc.getPitch());

        save();
    }

    /**
     * Get saved last location for a player (spectator location).
     */
    public Location getLastLocation(UUID uuid) {
        String path = "locations." + uuid;
        if (!stateConfig.contains(path + ".world")) {
            return null;
        }

        String worldName = stateConfig.getString(path + ".world");
        if (worldName == null || Bukkit.getWorld(worldName) == null) {
            return null;
        }

        return new Location(
                Bukkit.getWorld(worldName),
                stateConfig.getDouble(path + ".x"),
                stateConfig.getDouble(path + ".y"),
                stateConfig.getDouble(path + ".z"),
                (float) stateConfig.getDouble(path + ".yaw"),
                (float) stateConfig.getDouble(path + ".pitch")
        );
    }

    /**
     * Remove saved last location.
     */
    public void removeLastLocation(UUID uuid) {
        stateConfig.set("locations." + uuid, null);
        save();
    }

    /**
     * Get saved fighter location (from full state save).
     */
    public Location getFighterLastLocation(UUID uuid) {
        String path = "states." + uuid + ".last-location";
        if (!stateConfig.contains(path + ".world")) {
            return null;
        }

        String worldName = stateConfig.getString(path + ".world");
        if (worldName == null || Bukkit.getWorld(worldName) == null) {
            return null;
        }

        return new Location(
                Bukkit.getWorld(worldName),
                stateConfig.getDouble(path + ".x"),
                stateConfig.getDouble(path + ".y"),
                stateConfig.getDouble(path + ".z"),
                (float) stateConfig.getDouble(path + ".yaw"),
                (float) stateConfig.getDouble(path + ".pitch")
        );
    }

    /**
     * Restore a player's full state and remove it from file.
     */
    public void restoreState(Player player) {
        String path = "states." + player.getUniqueId();
        if (!stateConfig.contains(path)) {
            return;
        }

        ItemStack[] inventory = deserializeItemStacks(stateConfig.getString(path + ".inventory", ""));
        ItemStack[] armor = deserializeItemStacks(stateConfig.getString(path + ".armor", ""));
        ItemStack[] offhand = deserializeItemStacks(stateConfig.getString(path + ".offhand", ""));

        player.getInventory().clear();
        player.getInventory().setContents(inventory);
        player.getInventory().setArmorContents(armor);
        if (offhand.length > 0 && offhand[0] != null) {
            player.getInventory().setItemInOffHand(offhand[0]);
        }

        player.setLevel(stateConfig.getInt(path + ".xp-level", 0));
        player.setExp((float) stateConfig.getDouble(path + ".xp-progress", 0.0));

        stateConfig.set(path, null);
        save();
    }

    /**
     * Check if a player has a saved full state.
     */
    public boolean hasState(UUID uuid) {
        return stateConfig.contains("states." + uuid);
    }

    /**
     * Check if a player has a saved location.
     */
    public boolean hasLastLocation(UUID uuid) {
        return stateConfig.contains("locations." + uuid);
    }

    /**
     * Get all UUIDs that have saved locations (for event stop restore).
     */
    public java.util.Set<String> getAllSavedLocationUUIDs() {
        if (!stateConfig.contains("locations")) {
            return java.util.Collections.emptySet();
        }
        return stateConfig.getConfigurationSection("locations").getKeys(false);
    }

    // ── Serialization ─────────────────────────────────────────────────────────

    private String serializeItemStacks(ItemStack[] items) {
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
             BukkitObjectOutputStream dataOutput = new BukkitObjectOutputStream(outputStream)) {
            dataOutput.writeInt(items.length);
            for (ItemStack item : items) {
                dataOutput.writeObject(item);
            }
            return Base64Coder.encodeLines(outputStream.toByteArray());
        } catch (Exception e) {
            plugin.getLogger().log(Level.WARNING, "Failed to serialize items", e);
            return "";
        }
    }

    private ItemStack[] deserializeItemStacks(String data) {
        if (data == null || data.isEmpty()) {
            return new ItemStack[0];
        }
        try (ByteArrayInputStream inputStream = new ByteArrayInputStream(Base64Coder.decodeLines(data));
             BukkitObjectInputStream dataInput = new BukkitObjectInputStream(inputStream)) {
            int length = dataInput.readInt();
            ItemStack[] items = new ItemStack[length];
            for (int i = 0; i < length; i++) {
                items[i] = (ItemStack) dataInput.readObject();
            }
            return items;
        } catch (Exception e) {
            plugin.getLogger().log(Level.WARNING, "Failed to deserialize items", e);
            return new ItemStack[0];
        }
    }
}