package com.d4nger.smputils.listeners;

import com.d4nger.smputils.SMPUtils;
import com.d4nger.smputils.util.MessageUtil;
import com.d4nger.smputils.util.SoundUtil;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class PlayerMoveListener implements Listener {

    private final SMPUtils plugin;

    public PlayerMoveListener(SMPUtils plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();

        if (!plugin.getTeleportManager().isTeleporting(player.getUniqueId())) {
            return;
        }

        // Determine which type of teleport to check config for
        String teleportType = plugin.getTeleportManager().getTeleportType(player.getUniqueId());
        boolean cancelOnMove;
        double threshold;

        if ("spawn".equals(teleportType)) {
            cancelOnMove = plugin.getConfig().getBoolean("spawn.cancel-on-move", true);
            threshold = plugin.getConfig().getDouble("spawn.move-threshold", 0.5);
        } else {
            return;
        }

        if (!cancelOnMove) {
            return;
        }

        Location startLoc = plugin.getTeleportManager().getStartLocation(player.getUniqueId());
        if (startLoc == null) {
            return;
        }

        Location to = event.getTo();
        if (to == null) {
            return;
        }

        // Only check XZ movement (allow looking around)
        double distSq = Math.pow(startLoc.getX() - to.getX(), 2) + Math.pow(startLoc.getZ() - to.getZ(), 2);
        if (distSq > threshold * threshold) {
            plugin.getTeleportManager().cancelTeleport(player.getUniqueId());

            String cancelMsg = plugin.getConfig().getString("spawn.messages.cancelled-move",
                        "<color:#FF4444>ᴛᴇʟᴇᴘᴏʀᴛ ᴄᴀɴᴄᴇʟʟᴇᴅ! ʏᴏᴜ ᴍᴏᴠᴇᴅ.</color>");

            player.sendMessage(MessageUtil.prefixed(cancelMsg));
            SoundUtil.playError(player);
            player.resetTitle();
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        plugin.getTeleportManager().cancelTeleport(event.getPlayer().getUniqueId());
    }
}