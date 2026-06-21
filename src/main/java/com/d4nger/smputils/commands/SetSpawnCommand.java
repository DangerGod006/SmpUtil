package com.d4nger.smputils.commands;

import com.d4nger.smputils.SMPUtils;
import com.d4nger.smputils.util.MessageUtil;
import com.d4nger.smputils.util.SoundUtil;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * @author WAHAJ
 */
public final class SetSpawnCommand implements CommandExecutor {

    private final SMPUtils plugin;

    public SetSpawnCommand(SMPUtils plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(MessageUtil.prefixed(
                    plugin.getConfig().getString("messages.player-only",
                            "<color:#FF4444>ᴛʜɪꜱ ᴄᴏᴍᴍᴀɴᴅ ɪꜱ ꜰᴏʀ ᴘʟᴀʏᴇʀꜱ ᴏɴʟʏ!</color>")));
            return true;
        }

        if (!player.hasPermission("smputils.admin.setspawn")) {
            player.sendMessage(MessageUtil.prefixed(
                    plugin.getConfig().getString("messages.no-permission",
                            "<color:#FF4444>ʏᴏᴜ ᴅᴏɴ'ᴛ ʜᴀᴠᴇ ᴘᴇʀᴍɪꜱꜱɪᴏɴ!</color>")));
            SoundUtil.playError(player);
            return true;
        }

        plugin.getSpawnManager().setSpawn(player.getLocation());
        player.sendMessage(MessageUtil.prefixed(
                plugin.getConfig().getString("spawn.messages.spawn-set",
                        "<gradient:#58FF00:#29FF06>ꜱᴘᴀᴡɴ ʟᴏᴄᴀᴛɪᴏɴ ꜱᴇᴛ!</gradient>")));
        SoundUtil.playSuccess(player);
        return true;
    }
}