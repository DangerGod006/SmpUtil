package com.d4nger.smputils.util;

import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.logging.Level;
import java.util.logging.Logger;

public final class SoundUtil {

    private static final Logger LOGGER = Logger.getLogger("SMPUtils");

    private SoundUtil() {}

    public static void play(Player player, String soundName) {
        play(player, soundName, 1.0f, 1.0f);
    }

    public static void play(Player player, String soundName, float volume, float pitch) {
        if (player == null || soundName == null || soundName.isBlank()) {
            return;
        }
        try {
            Sound sound = Sound.valueOf(soundName.toUpperCase().trim());
            player.playSound(player.getLocation(), sound, volume, pitch);
        } catch (IllegalArgumentException e) {
            LOGGER.log(Level.WARNING, "Invalid sound in config: {0}", soundName);
        }
    }

    public static void playClick(Player player) {
        play(player, "UI_BUTTON_CLICK", 0.7f, 1.2f);
    }

    public static void playOpen(Player player) {
        play(player, "BLOCK_CHEST_OPEN", 0.8f, 1.0f);
    }

    public static void playClose(Player player) {
        play(player, "BLOCK_CHEST_CLOSE", 0.8f, 1.0f);
    }

    public static void playSuccess(Player player) {
        play(player, "ENTITY_PLAYER_LEVELUP", 0.6f, 1.5f);
    }

    public static void playError(Player player) {
        play(player, "ENTITY_VILLAGER_NO", 0.8f, 0.8f);
    }

    public static void playTeleport(Player player) {
        play(player, "ENTITY_ENDERMAN_TELEPORT", 0.8f, 1.0f);
    }

    public static void playTick(Player player) {
        play(player, "BLOCK_NOTE_BLOCK_HAT", 0.5f, 1.0f);
    }

    public static void playDelete(Player player) {
        play(player, "ENTITY_ITEM_BREAK", 0.8f, 0.8f);
    }
}