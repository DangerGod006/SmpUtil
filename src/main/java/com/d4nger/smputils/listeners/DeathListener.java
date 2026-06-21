package com.d4nger.smputils.listeners;

import com.d4nger.smputils.SMPUtils;
import com.d4nger.smputils.util.MessageUtil;
import com.d4nger.smputils.util.SoundUtil;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

public final class DeathListener implements Listener {

    private final SMPUtils plugin;

    public DeathListener(SMPUtils plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        plugin.getBackManager().recordDeath(player);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        if (!plugin.getBackManager().isTeleporting(player.getUniqueId())) return;

        boolean cancelOnMove = plugin.getConfig().getBoolean("back.cancel-on-move", true);
        if (!cancelOnMove) return;

        double threshold = plugin.getConfig().getDouble("back.move-threshold", 0.5);
        Location from = event.getFrom();
        Location to = event.getTo();
        if (to == null) return;

        double distSq = Math.pow(from.getX() - to.getX(), 2) + Math.pow(from.getZ() - to.getZ(), 2);
        if (distSq > threshold * threshold) {
            plugin.getBackManager().cancelBack(player.getUniqueId());
            player.sendMessage(MessageUtil.prefixed(
                    plugin.getConfig().getString("back.messages.cancelled-move",
                            "<color:#FF4444>ᴛᴇʟᴇᴘᴏʀᴛ ᴄᴀɴᴄᴇʟʟᴇᴅ! ʏᴏᴜ ᴍᴏᴠᴇᴅ.</color>")));
            SoundUtil.playError(player);
            player.resetTitle();
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        plugin.getBackManager().notifyRespawn(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        plugin.getBackManager().cancelBack(event.getPlayer().getUniqueId());
    }
}
