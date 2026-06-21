package com.d4nger.smputils.managers;

import com.d4nger.smputils.SMPUtils;
import com.d4nger.smputils.util.MessageUtil;
import com.d4nger.smputils.util.SoundUtil;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public final class ReminderManager {

    private final SMPUtils plugin;
    private final File dataFile;
    private FileConfiguration dataConfig;

    // Track total playtime per player (in ticks, saved as minutes)
    private final Map<UUID, Long> playtimeTicksSession = new ConcurrentHashMap<>();
    // Loaded total playtime from file (in minutes)
    private final Map<UUID, Double> playtimeSavedMinutes = new ConcurrentHashMap<>();
    // Track when player joined this session (for calculating session time)
    private final Map<UUID, Long> sessionJoinTick = new ConcurrentHashMap<>();
    // Active reminder tasks per player
    private final Map<UUID, BukkitTask> reminderTasks = new ConcurrentHashMap<>();
    // Track if player is first-time join
    private final Set<UUID> knownPlayers = ConcurrentHashMap.newKeySet();
    // Track last reminder index to cycle through messages
    private final Map<UUID, Integer> lastReminderIndex = new ConcurrentHashMap<>();
    // Playtime tracker task
    private BukkitTask playtimeTracker;
    // Random for picking messages
    private final Random random = new Random();

    public ReminderManager(SMPUtils plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "playtime.yml");
        load();
        startPlaytimeTracker();
    }

    private void load() {
        if (!dataFile.exists()) {
            try {
                dataFile.getParentFile().mkdirs();
                dataFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().log(Level.SEVERE, "Could not create playtime.yml", e);
            }
        }
        dataConfig = YamlConfiguration.loadConfiguration(dataFile);

        // Load known players and their playtime
        ConfigurationSection playersSection = dataConfig.getConfigurationSection("players");
        if (playersSection != null) {
            for (String uuidStr : playersSection.getKeys(false)) {
                try {
                    UUID uuid = UUID.fromString(uuidStr);
                    knownPlayers.add(uuid);
                    double minutes = playersSection.getDouble(uuidStr + ".playtime-minutes", 0.0);
                    playtimeSavedMinutes.put(uuid, minutes);
                } catch (IllegalArgumentException ignored) {}
            }
        }
    }

    /**
     * Runs every second (20 ticks) to track online player session time.
     */
    private void startPlaytimeTracker() {
        playtimeTracker = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                UUID uuid = player.getUniqueId();
                playtimeTicksSession.merge(uuid, 20L, Long::sum);
            }
        }, 20L, 20L);
    }

    /**
     * Get total playtime in minutes (saved + current session).
     */
    public double getTotalPlaytimeMinutes(UUID playerId) {
        double saved = playtimeSavedMinutes.getOrDefault(playerId, 0.0);
        long sessionTicks = playtimeTicksSession.getOrDefault(playerId, 0L);
        double sessionMinutes = sessionTicks / 1200.0; // 20 ticks/sec * 60 sec = 1200 ticks/min
        return saved + sessionMinutes;
    }

    /**
     * Check if this player has exceeded the stop threshold.
     */
    public boolean hasCompletedReminders(UUID playerId) {
        double stopAfter = plugin.getConfig().getDouble("join-reminder.stop-after-minutes", 30);
        return getTotalPlaytimeMinutes(playerId) >= stopAfter;
    }

    /**
     * Check if this is the player's very first time joining.
     */
    public boolean isFirstJoin(UUID playerId) {
        return !knownPlayers.contains(playerId);
    }

    /**
     * Called when player joins the server.
     */
    public void handlePlayerJoin(Player player) {
        if (!plugin.getConfig().getBoolean("join-reminder.enabled", true)) {
            return;
        }

        UUID uuid = player.getUniqueId();
        boolean firstJoin = isFirstJoin(uuid);

        // Mark player as known
        knownPlayers.add(uuid);

        // Reset session ticks for this join
        playtimeTicksSession.put(uuid, 0L);
        sessionJoinTick.put(uuid, (long) Bukkit.getCurrentTick());

        // If player already completed 30+ min, do nothing
        if (hasCompletedReminders(uuid)) {
            savePlayerData(uuid);
            return;
        }

        // Save that this player exists
        savePlayerData(uuid);

        // Send join message after small delay (let player load in)
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) {
                return;
            }

            if (firstJoin) {
                sendFirstJoinMessage(player);
            } else {
                sendWelcomeBackMessage(player);
            }

            // Start the reminder schedule
            startReminderSchedule(player);
        }, 40L); // 2 second delay
    }

    /**
     * Called when player quits the server.
     */
    public void handlePlayerQuit(Player player) {
        UUID uuid = player.getUniqueId();

        // Cancel active reminder task
        BukkitTask task = reminderTasks.remove(uuid);
        if (task != null) {
            task.cancel();
        }

        // Save accumulated playtime
        double saved = playtimeSavedMinutes.getOrDefault(uuid, 0.0);
        long sessionTicks = playtimeTicksSession.getOrDefault(uuid, 0L);
        double sessionMinutes = sessionTicks / 1200.0;
        double totalMinutes = saved + sessionMinutes;

        playtimeSavedMinutes.put(uuid, totalMinutes);
        playtimeTicksSession.remove(uuid);
        sessionJoinTick.remove(uuid);
        lastReminderIndex.remove(uuid);

        savePlayerData(uuid);
    }

    /**
     * Sends the first-join welcome message with recipe info.
     */
    private void sendFirstJoinMessage(Player player) {
        List<String> lines = plugin.getConfig().getStringList("join-reminder.messages.first-join-welcome");
        if (lines.isEmpty()) {
            return;
        }

        for (String line : lines) {
            player.sendMessage(MessageUtil.parse(line));
        }

        String sound = plugin.getConfig().getString("join-reminder.sounds.first-join", "ENTITY_PLAYER_LEVELUP");
        float volume = (float) plugin.getConfig().getDouble("join-reminder.sounds.first-join-volume", 0.8);
        float pitch = (float) plugin.getConfig().getDouble("join-reminder.sounds.first-join-pitch", 1.0);
        SoundUtil.play(player, sound, volume, pitch);
    }

    /**
     * Sends welcome back message for returning players.
     */
    private void sendWelcomeBackMessage(Player player) {
        List<String> lines = plugin.getConfig().getStringList("join-reminder.messages.welcome-back");
        if (lines.isEmpty()) {
            return;
        }

        for (String line : lines) {
            player.sendMessage(MessageUtil.parse(line));
        }

        String sound = plugin.getConfig().getString("join-reminder.sounds.welcome-back", "BLOCK_NOTE_BLOCK_CHIME");
        float volume = (float) plugin.getConfig().getDouble("join-reminder.sounds.welcome-back-volume", 0.7);
        float pitch = (float) plugin.getConfig().getDouble("join-reminder.sounds.welcome-back-pitch", 1.3);
        SoundUtil.play(player, sound, volume, pitch);
    }

    /**
     * Starts the repeating reminder schedule for a player.
     *
     * Logic:
     * - Check current total playtime
     * - If < phase1-end (10 min): send every phase1-interval (2 min)
     * - If >= phase1-end and < stop-after (30 min): send every phase2-interval (5 min)
     * - If >= stop-after: stop sending
     *
     * We use a single repeating task that checks every 30 seconds
     * and decides whether to send based on elapsed time.
     */
    private void startReminderSchedule(Player player) {
        UUID uuid = player.getUniqueId();

        // Cancel existing task if any
        BukkitTask existing = reminderTasks.remove(uuid);
        if (existing != null) {
            existing.cancel();
        }

        // Configuration values
        double phase1End = plugin.getConfig().getDouble("join-reminder.phase1.end-minutes", 10);
        double phase1Interval = plugin.getConfig().getDouble("join-reminder.phase1.interval-minutes", 2);
        double phase2Interval = plugin.getConfig().getDouble("join-reminder.phase2.interval-minutes", 5);
        double stopAfter = plugin.getConfig().getDouble("join-reminder.stop-after-minutes", 30);

        // Use a checker that runs every 10 seconds to accurately track time
        // Track last send time to calculate intervals
        final long[] lastSendTick = {Bukkit.getCurrentTick()};

        BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (!player.isOnline()) {
                BukkitTask t = reminderTasks.remove(uuid);
                if (t != null) {
                    t.cancel();
                }
                return;
            }

            double totalPlaytime = getTotalPlaytimeMinutes(uuid);

            // Check if we should stop permanently
            if (totalPlaytime >= stopAfter) {
                BukkitTask t = reminderTasks.remove(uuid);
                if (t != null) {
                    t.cancel();
                }
                return;
            }

            // Determine current interval based on phase
            double currentInterval;
            if (totalPlaytime < phase1End) {
                currentInterval = phase1Interval;
            } else {
                currentInterval = phase2Interval;
            }

            // Calculate ticks since last send
            long currentTick = Bukkit.getCurrentTick();
            long ticksSinceLastSend = currentTick - lastSendTick[0];
            double minutesSinceLastSend = ticksSinceLastSend / 1200.0;

            // Check if enough time has passed to send next reminder
            if (minutesSinceLastSend >= currentInterval) {
                sendReminderMessage(player);
                lastSendTick[0] = currentTick;
            }

        }, 200L, 200L); // Check every 10 seconds (200 ticks)

        reminderTasks.put(uuid, task);
    }

    /**
     * Sends a random reminder message from the configured list.
     */
    private void sendReminderMessage(Player player) {
        List<Map<?, ?>> reminders = plugin.getConfig().getMapList("join-reminder.messages.reminders");
        if (reminders.isEmpty()) {
            return;
        }

        // Pick next reminder (cycle through them)
        UUID uuid = player.getUniqueId();
        int lastIndex = lastReminderIndex.getOrDefault(uuid, -1);
        int nextIndex = (lastIndex + 1) % reminders.size();
        lastReminderIndex.put(uuid, nextIndex);

        Map<?, ?> reminderMap = reminders.get(nextIndex);
        Object linesObj = reminderMap.get("lines");

        if (linesObj instanceof List<?> linesList) {
            for (Object lineObj : linesList) {
                if (lineObj instanceof String line) {
                    player.sendMessage(MessageUtil.parse(line));
                }
            }
        }

        // Play reminder sound
        String sound = plugin.getConfig().getString("join-reminder.sounds.reminder", "ENTITY_EXPERIENCE_ORB_PICKUP");
        float volume = (float) plugin.getConfig().getDouble("join-reminder.sounds.reminder-volume", 0.8);
        float pitch = (float) plugin.getConfig().getDouble("join-reminder.sounds.reminder-pitch", 1.2);
        SoundUtil.play(player, sound, volume, pitch);
    }

    /**
     * Save player data to file.
     */
    private void savePlayerData(UUID playerId) {
        String path = "players." + playerId.toString();
        double totalMinutes = getTotalPlaytimeMinutes(playerId);
        dataConfig.set(path + ".playtime-minutes", Math.round(totalMinutes * 100.0) / 100.0);
        dataConfig.set(path + ".known", true);
        saveAsync();
    }

    private void saveAsync() {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, this::saveSync);
    }

    private synchronized void saveSync() {
        try {
            dataConfig.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not save playtime.yml", e);
        }
    }

    /**
     * Save all online players' data.
     */
    public void saveAll() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            UUID uuid = player.getUniqueId();
            double saved = playtimeSavedMinutes.getOrDefault(uuid, 0.0);
            long sessionTicks = playtimeTicksSession.getOrDefault(uuid, 0L);
            double sessionMinutes = sessionTicks / 1200.0;
            playtimeSavedMinutes.put(uuid, saved + sessionMinutes);
            playtimeTicksSession.put(uuid, 0L);
            savePlayerData(uuid);
        }
        saveSync();
    }

    /**
     * Shutdown - cancel all tasks, save all data.
     */
    public void shutdown() {
        if (playtimeTracker != null) {
            playtimeTracker.cancel();
        }
        for (Map.Entry<UUID, BukkitTask> entry : reminderTasks.entrySet()) {
            entry.getValue().cancel();
        }
        reminderTasks.clear();

        // Save all before shutdown
        for (Player player : Bukkit.getOnlinePlayers()) {
            UUID uuid = player.getUniqueId();
            double saved = playtimeSavedMinutes.getOrDefault(uuid, 0.0);
            long sessionTicks = playtimeTicksSession.getOrDefault(uuid, 0L);
            double totalMinutes = saved + (sessionTicks / 1200.0);
            String path = "players." + uuid.toString();
            dataConfig.set(path + ".playtime-minutes", Math.round(totalMinutes * 100.0) / 100.0);
            dataConfig.set(path + ".known", true);
        }
        saveSync();
    }

    /**
     * Reload data from file.
     */
    public void reload() {
        // Cancel all tasks
        for (BukkitTask task : reminderTasks.values()) {
            task.cancel();
        }
        reminderTasks.clear();

        load();

        // Restart reminders for online players
        if (plugin.getConfig().getBoolean("join-reminder.enabled", true)) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                UUID uuid = player.getUniqueId();
                if (!hasCompletedReminders(uuid)) {
                    startReminderSchedule(player);
                }
            }
        }
    }
}