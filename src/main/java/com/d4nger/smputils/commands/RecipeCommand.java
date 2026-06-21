package com.d4nger.smputils.commands;

import com.d4nger.smputils.SMPUtils;
import com.d4nger.smputils.gui.RecipeListGUI;
import com.d4nger.smputils.util.MessageUtil;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class RecipeCommand implements CommandExecutor {

    private final SMPUtils plugin;

    public RecipeCommand(SMPUtils plugin) {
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

        RecipeListGUI gui = new RecipeListGUI(plugin);
        gui.open(player);
        return true;
    }
}