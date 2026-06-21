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

public final class TeleportManager {

    private final SMPUtils plugin;
    private final Map<UUID, TeleportData> activeTeleports = new ConcurrentHashMap<>();

    public TeleportManager(SMPUtils plugin) {
        this.plugin = plugin;
    }

    public boolean isTeleporting(UUID playerId) {
        return activeTeleports.containsKey(playerId);
    }

    public void cancelTeleport(UUID playerId) {
        TeleportData data = activeTeleports.remove(playerId);
        if (data != null && data.task != null) {
            data.task.cancel();
        }
    }

    public Location getStartLocation(UUID playerId) {
        TeleportData data = activeTeleports.get(playerId);
        return data != null ? data.startLocation : null;
    }

    public void startSpawnTeleport(Player player) {
        SpawnManager spawnManager = plugin.getSpawnManager();
        if (!spawnManager.hasSpawn()) {
            player.sendMessage(MessageUtil.prefixed(
                    plugin.getConfig().getString("spawn.messages.no-spawn",
                            "<color:#FF4444>ɴᴏ ꜱᴘᴀᴡɴ ʟᴏᴄᴀᴛɪᴏɴ ꜱᴇᴛ!</color>")));
            SoundUtil.playError(player);
            return;
        }

        if (isTeleporting(player.getUniqueId())) {
            player.sendMessage(MessageUtil.prefixed(
                    plugin.getConfig().getString("spawn.messages.already-teleporting",
                            "<color:#FF4444>ʏᴏᴜ ᴀʀᴇ ᴀʟʀᴇᴀᴅʏ ᴛᴇʟᴇᴘᴏʀᴛɪɴɢ!</color>")));
            SoundUtil.playError(player);
            return;
        }

        int countdown = plugin.getConfig().getInt("spawn.countdown-seconds", 5);
        String tickSound = plugin.getConfig().getString("spawn.sounds.countdown-tick", "BLOCK_NOTE_BLOCK_HAT");
        String teleportSound = plugin.getConfig().getString("spawn.sounds.teleport", "ENTITY_ENDERMAN_TELEPORT");
        String titleMsg = plugin.getConfig().getString("spawn.messages.teleporting-title",
                "<b><gradient:#58FF00:#29FF06>ᴛᴇʟᴇᴘᴏʀᴛɪɴɢ...</gradient></b>");
        String subtitleMsg = plugin.getConfig().getString("spawn.messages.teleporting-subtitle",
                "<gradient:#58FF00:#29FF06>ɪɴ {seconds} ꜱᴇᴄᴏɴᴅꜱ</gradient>");
        String teleportedMsg = plugin.getConfig().getString("spawn.messages.teleported",
                "<gradient:#58FF00:#29FF06>ᴛᴇʟᴇᴘᴏʀᴛᴇᴅ ᴛᴏ ꜱᴘᴀᴡɴ!</gradient>");

        Location destination = spawnManager.getSpawn();

        startCountdown(player, countdown, destination, tickSound, teleportSound,
                titleMsg, subtitleMsg, teleportedMsg, "spawn");
    }

    public void startHomeTeleport(Player player, String homeName, Location destination) {
        // Home feature removed
    }

    private void startCountdown(Player player, int seconds, Location destination,
                                String tickSound, String teleportSound,
                                String titleMsg, String subtitleMsg, String teleportedMsg,
                                String type) {
        Location startLoc = player.getLocation().clone();

        BukkitTask task = new BukkitRunnable() {
            int remaining = seconds;

            @Override
            public void run() {
                if (!player.isOnline()) {
                    activeTeleports.remove(player.getUniqueId());
                    cancel();
                    return;
                }

                if (!isTeleporting(player.getUniqueId())) {
                    cancel();
                    return;
                }

                if (remaining <= 0) {
                    activeTeleports.remove(player.getUniqueId());
                    player.teleport(destination);
                    player.sendMessage(MessageUtil.prefixed(teleportedMsg));
                    SoundUtil.play(player, teleportSound, 0.8f, 1.0f);
                    MessageUtil.sendTitle(player, titleMsg, "", 0, 20, 10);
                    cancel();
                    return;
                }

                String subtitle = subtitleMsg.replace("{seconds}", String.valueOf(remaining));
                MessageUtil.sendTitle(player, titleMsg, subtitle, 0, 25, 5);
                MessageUtil.sendActionBar(player,
                        "<gradient:#AAAAAA:#CCCCCC>ᴅᴏɴ'ᴛ ᴍᴏᴠᴇ! {seconds}ꜱ ʀᴇᴍᴀɪɴɪɴɢ</gradient>"
                                .replace("{seconds}", String.valueOf(remaining)));
                SoundUtil.play(player, tickSound, 0.5f, 1.0f + (0.1f * (seconds - remaining)));

                remaining--;
            }
        }.runTaskTimer(plugin, 0L, 20L);

        activeTeleports.put(player.getUniqueId(), new TeleportData(startLoc, task, type));
    }

    public void cancelAll() {
        for (Map.Entry<UUID, TeleportData> entry : activeTeleports.entrySet()) {
            if (entry.getValue().task != null) {
                entry.getValue().task.cancel();
            }
        }
        activeTeleports.clear();
    }

    public String getTeleportType(UUID playerId) {
        TeleportData data = activeTeleports.get(playerId);
        return data != null ? data.type : null;
    }

    private record TeleportData(Location startLocation, BukkitTask task, String type) {}
}