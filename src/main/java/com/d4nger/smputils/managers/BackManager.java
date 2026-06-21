package com.d4nger.smputils.managers;

import com.d4nger.smputils.SMPUtils;
import com.d4nger.smputils.util.MessageUtil;
import com.d4nger.smputils.util.SoundUtil;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class BackManager {

    private final SMPUtils plugin;
    // death location + expiry task per player
    private final Map<UUID, DeathData> deathLocations = new ConcurrentHashMap<>();
    // active /back countdown tasks
    private final Map<UUID, BukkitTask> activeTasks = new ConcurrentHashMap<>();

    public BackManager(SMPUtils plugin) {
        this.plugin = plugin;
    }

    public boolean isEnabled() {
        return plugin.getConfig().getBoolean("back.enabled", true);
    }

    public void recordDeath(Player player) {
        if (!isEnabled()) {
            return;
        }

        int expireSeconds = plugin.getConfig().getInt("back.expire-seconds", 60);
        Location deathLoc = player.getLocation().clone();
        UUID uuid = player.getUniqueId();

        // Cancel any existing expiry task
        DeathData existing = deathLocations.get(uuid);
        if (existing != null && existing.expiryTask != null) {
            existing.expiryTask.cancel();
        }

        BukkitTask expiryTask = plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            deathLocations.remove(uuid);
        }, expireSeconds * 20L);

        deathLocations.put(uuid, new DeathData(deathLoc, System.currentTimeMillis() + (expireSeconds * 1000L), expiryTask));
    }

    public void notifyRespawn(Player player) {
        if (!isEnabled()) return;
        UUID uuid = player.getUniqueId();
        if (!hasDeathLocation(uuid)) return;

        int expireSeconds = plugin.getConfig().getInt("back.expire-seconds", 60);
        String deathMsg = plugin.getConfig().getString("back.messages.death-notify",
                "<gradient:#FF4444:#FF0000>ʏᴏᴜ ᴅɪᴇᴅ! ᴜꜱᴇ</gradient> <b><white>/ʙᴀᴄᴋ</white></b> <gradient:#FF4444:#FF0000>ᴛᴏ ʀᴇᴛᴜʀɴ ᴛᴏ ʏᴏᴜʀ ᴅᴇᴀᴛʜ ʟᴏᴄᴀᴛɪᴏɴ.</gradient>");
        String expireMsg = plugin.getConfig().getString("back.messages.expire-info",
                "<gradient:#FF8800:#FF4400>ᴇxᴘɪʀᴇꜱ ɪɴ</gradient> <white>{seconds}ꜱ</white>");

        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline() && hasDeathLocation(uuid)) {
                player.sendMessage(MessageUtil.prefixed(deathMsg));
                player.sendMessage(MessageUtil.prefixed(expireMsg.replace("{seconds}", String.valueOf(expireSeconds))));
                SoundUtil.play(player, plugin.getConfig().getString("back.sounds.respawn-notify", "BLOCK_AMETHYST_BLOCK_CHIME"), 0.8f, 1.2f);
            }
        }, 20L);
    }

    public boolean hasDeathLocation(UUID uuid) {
        return deathLocations.containsKey(uuid);
    }

    public long getRemainingSeconds(UUID uuid) {
        DeathData data = deathLocations.get(uuid);
        if (data == null) {
            return 0;
        }
        return Math.max(0, (data.expiryTime - System.currentTimeMillis()) / 1000);
    }

    public void startBackTeleport(Player player) {
        if (!isEnabled()) {
            player.sendMessage(MessageUtil.prefixed(
                    plugin.getConfig().getString("back.messages.disabled",
                            "<color:#FF4444>ʙᴀᴄᴋ ꜱʏꜱᴛᴇᴍ ɪꜱ ᴅɪꜱᴀʙʟᴇᴅ!</color>")));
            SoundUtil.playError(player);
            return;
        }

        UUID uuid = player.getUniqueId();

        if (!hasDeathLocation(uuid)) {
            player.sendMessage(MessageUtil.prefixed(
                    plugin.getConfig().getString("back.messages.no-death",
                            "<color:#FF4444>ɴᴏ ᴅᴇᴀᴛʜ ʟᴏᴄᴀᴛɪᴏɴ ꜰᴏᴜɴᴅ!</color>")));
            SoundUtil.playError(player);
            return;
        }

        if (activeTasks.containsKey(uuid)) {
            player.sendMessage(MessageUtil.prefixed(
                    plugin.getConfig().getString("back.messages.already-teleporting",
                            "<color:#FF4444>ʏᴏᴜ ᴀʀᴇ ᴀʟʀᴇᴀᴅʏ ᴛᴇʟᴇᴘᴏʀᴛɪɴɢ!</color>")));
            SoundUtil.playError(player);
            return;
        }

        int countdown = plugin.getConfig().getInt("back.countdown-seconds", 5);
        Location destination = deathLocations.get(uuid).location;
        long remaining = getRemainingSeconds(uuid);

        String titleMsg = plugin.getConfig().getString("back.messages.teleporting-title",
                "<b><gradient:#FF4444:#FF0000>ʀᴇᴛᴜʀɴɪɴɢ...</gradient></b>");
        String subtitleMsg = plugin.getConfig().getString("back.messages.teleporting-subtitle",
                "<gradient:#FF6600:#FF2200>ɪɴ {seconds} ꜱᴇᴄᴏɴᴅꜱ</gradient>");
        String teleportedMsg = plugin.getConfig().getString("back.messages.teleported",
                "<gradient:#FF4444:#FF0000>ᴛᴇʟᴇᴘᴏʀᴛᴇᴅ ᴛᴏ ᴅᴇᴀᴛʜ ʟᴏᴄᴀᴛɪᴏɴ!</gradient>");
        String tickSound = plugin.getConfig().getString("back.sounds.countdown-tick", "BLOCK_NOTE_BLOCK_BASEDRUM");
        String teleportSound = plugin.getConfig().getString("back.sounds.teleport", "ENTITY_ENDERMAN_TELEPORT");

        // Show expire info in action bar before starting
        player.sendMessage(MessageUtil.prefixed(
                plugin.getConfig().getString("back.messages.expire-info",
                        "<gradient:#FF8800:#FF4400>ᴇxᴘɪʀᴇꜱ ɪɴ</gradient> <white>{seconds}ꜱ</white>")
                        .replace("{seconds}", String.valueOf(remaining))));

        BukkitTask task = new BukkitRunnable() {
            int rem = countdown;

            @Override
            public void run() {
                if (!player.isOnline() || !hasDeathLocation(uuid)) {
                    activeTasks.remove(uuid);
                    cancel();
                    return;
                }

                if (rem <= 0) {
                    activeTasks.remove(uuid);
                    deathLocations.remove(uuid);
                    player.teleport(destination);
                    player.sendMessage(MessageUtil.prefixed(teleportedMsg));
                    SoundUtil.play(player, teleportSound, 0.8f, 1.0f);
                    MessageUtil.sendTitle(player, titleMsg, "", 0, 20, 10);
                    cancel();
                    return;
                }

                String subtitle = subtitleMsg.replace("{seconds}", String.valueOf(rem));
                MessageUtil.sendTitle(player, titleMsg, subtitle, 0, 25, 5);
                MessageUtil.sendActionBar(player,
                        "<gradient:#FF4444:#FF0000>ᴅᴏɴ'ᴛ ᴍᴏᴠᴇ! {seconds}ꜱ</gradient>"
                                .replace("{seconds}", String.valueOf(rem)));
                SoundUtil.play(player, tickSound, 0.5f, 1.0f + (0.1f * (countdown - rem)));
                rem--;
            }
        }.runTaskTimer(plugin, 0L, 20L);

        activeTasks.put(uuid, task);
    }

    public boolean isTeleporting(UUID uuid) {
        return activeTasks.containsKey(uuid);
    }

    public void cancelBack(UUID uuid) {
        BukkitTask task = activeTasks.remove(uuid);
        if (task != null) {
            task.cancel();
        }
    }

    public void clearAll() {
        activeTasks.forEach((uuid, task) -> task.cancel());
        activeTasks.clear();
        deathLocations.forEach((uuid, data) -> {
            if (data.expiryTask != null) {
                data.expiryTask.cancel();
            }
        });
        deathLocations.clear();
    }

    private record DeathData(Location location, long expiryTime, BukkitTask expiryTask) {}
}
