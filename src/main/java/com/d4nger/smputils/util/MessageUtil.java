package com.d4nger.smputils.util;

import com.d4nger.smputils.SMPUtils;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.Map;

public final class MessageUtil {

    private static final MiniMessage MINI = MiniMessage.miniMessage();
    private static String prefix = "";

    private MessageUtil() {}

    public static void init(SMPUtils plugin) {
        prefix = plugin.getConfig().getString("prefix",
                "<b><color:#FF0000>sᴍᴘ</color></b> <dark_gray>»</dark_gray> ");
    }

    public static Component parse(String miniMessage) {
        return MINI.deserialize(miniMessage);
    }

    public static Component prefixed(String miniMessage) {
        return MINI.deserialize(prefix + miniMessage);
    }

    public static Component parseWithPlaceholders(String miniMessage, Map<String, String> placeholders) {
        String result = miniMessage;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            result = result.replace(entry.getKey(), entry.getValue());
        }
        return MINI.deserialize(result);
    }

    public static Component prefixedWithPlaceholders(String miniMessage, Map<String, String> placeholders) {
        String result = prefix + miniMessage;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            result = result.replace(entry.getKey(), entry.getValue());
        }
        return MINI.deserialize(result);
    }

    public static void sendTitle(Player player, String title, String subtitle, int fadeIn, int stay, int fadeOut) {
        Title.Times times = Title.Times.times(
                Duration.ofMillis(fadeIn * 50L),
                Duration.ofMillis(stay * 50L),
                Duration.ofMillis(fadeOut * 50L)
        );
        Title titleObj = Title.title(
                MINI.deserialize(title),
                MINI.deserialize(subtitle),
                times
        );
        player.showTitle(titleObj);
    }

    public static void sendTitleWithPlaceholders(Player player, String title, String subtitle,
                                                 int fadeIn, int stay, int fadeOut,
                                                 Map<String, String> placeholders) {
        String resolvedTitle = title;
        String resolvedSubtitle = subtitle;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            resolvedTitle = resolvedTitle.replace(entry.getKey(), entry.getValue());
            resolvedSubtitle = resolvedSubtitle.replace(entry.getKey(), entry.getValue());
        }
        sendTitle(player, resolvedTitle, resolvedSubtitle, fadeIn, stay, fadeOut);
    }

    public static void sendActionBar(Player player, String message) {
        player.sendActionBar(MINI.deserialize(message));
    }

    public static void sendActionBarWithPlaceholders(Player player, String message, Map<String, String> placeholders) {
        String result = message;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            result = result.replace(entry.getKey(), entry.getValue());
        }
        player.sendActionBar(MINI.deserialize(result));
    }

    public static String getPrefix() {
        return prefix;
    }

    public static MiniMessage getMini() {
        return MINI;
    }
}