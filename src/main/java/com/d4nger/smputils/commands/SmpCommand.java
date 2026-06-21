package com.d4nger.smputils.commands;

import com.d4nger.smputils.SMPUtils;
import com.d4nger.smputils.gui.RecipeEditGUI;
import com.d4nger.smputils.listeners.EventListener;
import com.d4nger.smputils.managers.EventManager;
import com.d4nger.smputils.util.MessageUtil;
import org.bukkit.*;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Main /smp command — includes recipe edit + full event subcommands.
 * Styled with MiniMessage gradients matching plugin theme.
 * Author: D4NGER
 */
public final class SmpCommand implements CommandExecutor, TabCompleter {

    private final SMPUtils plugin;

    private static final String PERM_ADMIN = "smputils.admin";
    private static final String PERM_EVENT = "smputils.event";

    public SmpCommand(SMPUtils plugin) {
        this.plugin = plugin;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Helpers
    // ─────────────────────────────────────────────────────────────────────────

    private EventManager eventManager() {
        return plugin.getEventManager();
    }

    private String getPrefix() {
        return plugin.getConfig().getString("prefix",
                "<b><color:#FF0000>sᴍᴘ</color></b> <dark_gray>»</dark_gray> ");
    }

    private String getEventPrefix() {
        return plugin.getConfig().getString("event.messages.prefix",
                "<b><gradient:#FF6B35:#FFD700>ᴇᴠᴇɴᴛ</gradient></b>");
    }

    private String fullPrefix() {
        return getPrefix() + getEventPrefix() + " <dark_gray>»</dark_gray> ";
    }

    private void sendPrefixed(Player player, String miniMsg) {
        player.sendMessage(MessageUtil.parse(fullPrefix() + miniMsg));
    }

    private void sendEventMsg(Player player, String configKey) {
        String msg = plugin.getConfig().getString("event.messages." + configKey, "");
        player.sendMessage(MessageUtil.parse(fullPrefix() + msg));
    }

    private void sendEventMsg(Player player, String configKey, Map<String, String> replacements) {
        String msg = plugin.getConfig().getString("event.messages." + configKey, "");
        for (Map.Entry<String, String> entry : replacements.entrySet()) {
            msg = msg.replace(entry.getKey(), entry.getValue());
        }
        player.sendMessage(MessageUtil.parse(fullPrefix() + msg));
    }

    private void playSoundFromConfig(Player player, String key) {
        try {
            String soundName = plugin.getConfig().getString("event.sounds." + key, "UI_BUTTON_CLICK");
            Sound sound = Sound.valueOf(soundName);
            player.playSound(player.getLocation(), sound, 1f, 1f);
        } catch (IllegalArgumentException ignored) {
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Command Dispatch
    // ─────────────────────────────────────────────────────────────────────────

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {

        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        String sub = args[0].toLowerCase();

        if (sub.equals("edit")) {
            return handleEdit(sender);
        }

        if (sub.equals("event")) {
            return handleEvent(sender, args);
        }

        if (sub.equals("reload")) {
            return handleReload(sender);
        }

        sendHelp(sender);
        return true;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  /smp edit
    // ─────────────────────────────────────────────────────────────────────────

    private boolean handleEdit(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(MessageUtil.parse(getPrefix() +
                    plugin.getConfig().getString("messages.player-only", "")));
            return true;
        }
        if (!player.hasPermission(PERM_ADMIN)) {
            player.sendMessage(MessageUtil.parse(getPrefix() +
                    plugin.getConfig().getString("messages.no-permission", "")));
            return true;
        }
        new RecipeEditGUI(plugin).open(player);
        return true;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  /smp reload
    // ─────────────────────────────────────────────────────────────────────────

    private boolean handleReload(CommandSender sender) {
        if (!sender.hasPermission(PERM_ADMIN)) {
            if (sender instanceof Player player) {
                player.sendMessage(MessageUtil.parse(getPrefix() +
                        plugin.getConfig().getString("messages.no-permission", "")));
            }
            return true;
        }
        plugin.reloadPlugin();
        sender.sendMessage(MessageUtil.parse(getPrefix() +
                plugin.getConfig().getString("messages.config-reloaded", "")));
        return true;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  /smp event <sub>
    // ─────────────────────────────────────────────────────────────────────────

    private boolean handleEvent(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(MessageUtil.parse(getPrefix() +
                    plugin.getConfig().getString("messages.player-only", "")));
            return true;
        }
        if (!player.hasPermission(PERM_EVENT) && !player.hasPermission(PERM_ADMIN)) {
            player.sendMessage(MessageUtil.parse(getPrefix() +
                    plugin.getConfig().getString("messages.no-permission", "")));
            return true;
        }

        if (args.length < 2) {
            sendEventHelp(player);
            return true;
        }

        String eventSub = args[1].toLowerCase();

        return switch (eventSub) {

            // ── start ────────────────────────────────────────────────────────
            case "start" -> {
                if (eventManager().isEventMode()) {
                    sendPrefixed(player, "<gradient:#FF4444:#FF0000>ᴇᴠᴇɴᴛ ᴍᴏᴅᴇ ɪꜱ ᴀʟʀᴇᴀᴅʏ ᴀᴄᴛɪᴠᴇ!</gradient>");
                    yield true;
                }
                if (!eventManager().isArenaSet()) {
                    sendEventMsg(player, "arena-not-set");
                    yield true;
                }
                eventManager().startEvent();
                yield true;
            }

            // ── stop ─────────────────────────────────────────────────────────
            case "stop" -> {
                if (!eventManager().isEventMode()) {
                    sendPrefixed(player, "<gradient:#FF4444:#FF0000>ᴇᴠᴇɴᴛ ᴍᴏᴅᴇ ɪꜱ ɴᴏᴛ ᴀᴄᴛɪᴠᴇ!</gradient>");
                    yield true;
                }
                eventManager().stopEvent();
                yield true;
            }

            // ── wand ─────────────────────────────────────────────────────────
            case "wand" -> {
                player.getInventory().addItem(EventListener.createWand());
                sendEventMsg(player, "wand-given");
                playSoundFromConfig(player, "wand-give");
                yield true;
            }

            // ── resetarena ───────────────────────────────────────────────────
            case "resetarena" -> {
                if (!eventManager().isArenaSet()) {
                    sendEventMsg(player, "arena-not-set");
                    yield true;
                }
                eventManager().resetArena();
                sendEventMsg(player, "arena-reset");
                playSoundFromConfig(player, "arena-reset");
                yield true;
            }

            // ── snapshot ─────────────────────────────────────────────────────
            case "snapshot" -> {
                if (!eventManager().isArenaSet()) {
                    sendEventMsg(player, "arena-not-set");
                    yield true;
                }
                eventManager().takeSnapshot();
                sendEventMsg(player, "snapshot-saved");
                yield true;
            }

            // ── setpos <1|2> ─────────────────────────────────────────────────
            case "setpos" -> {
                if (args.length < 3) {
                    sendPrefixed(player, "<gradient:#AAAAAA:#CCCCCC>ᴜꜱᴀɢᴇ:</gradient> <white>/smp event setpos <1|2></white>");
                    yield true;
                }
                int idx;
                try {
                    idx = Integer.parseInt(args[2]);
                } catch (NumberFormatException e) {
                    sendPrefixed(player, "<gradient:#FF4444:#FF0000>ɪɴᴠᴀʟɪᴅ ᴘᴏꜱɪᴛɪᴏɴ ɪɴᴅᴇx!</gradient>");
                    yield true;
                }
                if (idx != 1 && idx != 2) {
                    sendPrefixed(player, "<gradient:#FF4444:#FF0000>ᴘᴏꜱɪᴛɪᴏɴ ᴍᴜꜱᴛ ʙᴇ 1 ᴏʀ 2!</gradient>");
                    yield true;
                }
                eventManager().setSpawnPos(idx, player.getLocation());
                sendEventMsg(player, "spawn-pos-set", Map.of("{index}", String.valueOf(idx)));
                playSoundFromConfig(player, "pos-set");
                yield true;
            }

            // ── kitcreate <name> ─────────────────────────────────────────────
            case "kitcreate" -> {
                if (args.length < 3) {
                    sendPrefixed(player, "<gradient:#AAAAAA:#CCCCCC>ᴜꜱᴀɢᴇ:</gradient> <white>/smp event kitcreate <name></white>");
                    yield true;
                }
                String kitName = args[2].toLowerCase();
                eventManager().saveKit(kitName, player);
                sendEventMsg(player, "kit-saved", Map.of("{name}", kitName));
                playSoundFromConfig(player, "kit-saved");
                yield true;
            }

            // ── kitdelete <name> ─────────────────────────────────────────────
            case "kitdelete" -> {
                if (args.length < 3) {
                    sendPrefixed(player, "<gradient:#AAAAAA:#CCCCCC>ᴜꜱᴀɢᴇ:</gradient> <white>/smp event kitdelete <name></white>");
                    yield true;
                }
                String kitName = args[2].toLowerCase();
                if (!eventManager().kitExists(kitName)) {
                    sendEventMsg(player, "kit-not-found", Map.of("{name}", kitName));
                    yield true;
                }
                eventManager().deleteKit(kitName);
                sendEventMsg(player, "kit-deleted", Map.of("{name}", kitName));
                playSoundFromConfig(player, "kit-deleted");
                yield true;
            }

            // ── fight <p1> <p2> <kit> ────────────────────────────────────────
            case "fight" -> {
                if (args.length < 5) {
                    sendPrefixed(player, "<gradient:#AAAAAA:#CCCCCC>ᴜꜱᴀɢᴇ:</gradient> <white>/smp event fight <player1> <player2> <kit></white>");
                    yield true;
                }

                Player p1 = Bukkit.getPlayerExact(args[2]);
                Player p2 = Bukkit.getPlayerExact(args[3]);
                String kitName = args[4].toLowerCase();

                if (p1 == null) {
                    sendEventMsg(player, "player-not-online", Map.of("{name}", args[2]));
                    yield true;
                }
                if (p2 == null) {
                    sendEventMsg(player, "player-not-online", Map.of("{name}", args[3]));
                    yield true;
                }
                if (p1.equals(p2)) {
                    sendEventMsg(player, "same-player");
                    yield true;
                }

                String errorKey = eventManager().startFight(p1, p2, kitName);
                if (errorKey != null) {
                    if (errorKey.equals("kit-not-found")) {
                        sendEventMsg(player, errorKey, Map.of("{name}", kitName));
                    } else {
                        sendEventMsg(player, errorKey);
                    }
                }
                yield true;
            }

            // ── info ─────────────────────────────────────────────────────────
            case "info" -> {
                sendPrefixed(player, "");
                player.sendMessage(MessageUtil.parse(
                        "  <b><gradient:#FFD700:#FFA500>--- ᴇᴠᴇɴᴛ ɪɴꜰᴏ ---</gradient></b>"));
                player.sendMessage(MessageUtil.parse(
                        "  <gradient:#AAAAAA:#CCCCCC>ᴍᴏᴅᴇ:</gradient> " +
                                (eventManager().isEventMode()
                                        ? "<b><gradient:#58FF00:#29FF06>ᴏɴ</gradient></b>"
                                        : "<b><gradient:#FF4444:#FF0000>ᴏꜰꜰ</gradient></b>")));
                player.sendMessage(MessageUtil.parse(
                        "  <gradient:#AAAAAA:#CCCCCC>ᴀʀᴇɴᴀ ꜱᴇᴛ:</gradient> " +
                                (eventManager().isArenaSet()
                                        ? "<gradient:#58FF00:#29FF06>ʏᴇꜱ</gradient>"
                                        : "<gradient:#FF4444:#FF0000>ɴᴏ</gradient>")));
                player.sendMessage(MessageUtil.parse(
                        "  <gradient:#AAAAAA:#CCCCCC>ꜰɪɢʜᴛ ᴀᴄᴛɪᴠᴇ:</gradient> " +
                                (eventManager().isFightActive()
                                        ? "<gradient:#58FF00:#29FF06>ʏᴇꜱ</gradient>"
                                        : "<gradient:#FF4444:#FF0000>ɴᴏ</gradient>")));

                Set<String> kits = eventManager().getKitNames();
                String kitList = kits.isEmpty() ? "<gradient:#FF4444:#FF0000>ɴᴏɴᴇ</gradient>"
                        : "<white>" + String.join(", ", kits) + "</white>";
                player.sendMessage(MessageUtil.parse(
                        "  <gradient:#AAAAAA:#CCCCCC>ᴋɪᴛꜱ:</gradient> " + kitList));
                player.sendMessage(MessageUtil.parse(""));
                yield true;
            }

            default -> {
                sendEventHelp(player);
                yield true;
            }
        };
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Help Messages (Styled)
    // ─────────────────────────────────────────────────────────────────────────

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(MessageUtil.parse(""));
        sender.sendMessage(MessageUtil.parse(
                "  <b><gradient:#FFD700:#FFA500>--- ꜱᴍᴘ ᴜᴛɪʟꜱ ᴄᴏᴍᴍᴀɴᴅꜱ ---</gradient></b>"));
        sender.sendMessage(MessageUtil.parse(
                "  <gradient:#FFD700:#FFA500>→</gradient> <white>/smp edit</white> <dark_gray>-</dark_gray> <gradient:#AAAAAA:#CCCCCC>ᴏᴘᴇɴ ʀᴇᴄɪᴘᴇ ᴇᴅɪᴛᴏʀ</gradient>"));
        sender.sendMessage(MessageUtil.parse(
                "  <gradient:#FFD700:#FFA500>→</gradient> <white>/smp event</white> <dark_gray>-</dark_gray> <gradient:#AAAAAA:#CCCCCC>ᴇᴠᴇɴᴛ ꜱʏꜱᴛᴇᴍ ᴄᴏᴍᴍᴀɴᴅꜱ</gradient>"));
        sender.sendMessage(MessageUtil.parse(
                "  <gradient:#FFD700:#FFA500>→</gradient> <white>/smp reload</white> <dark_gray>-</dark_gray> <gradient:#AAAAAA:#CCCCCC>ʀᴇʟᴏᴀᴅ ᴄᴏɴꜰɪɢ</gradient>"));
        sender.sendMessage(MessageUtil.parse(""));
    }

    private void sendEventHelp(Player player) {
        player.sendMessage(MessageUtil.parse(""));
        player.sendMessage(MessageUtil.parse(
                "  <b><gradient:#FF6B35:#FFD700>--- ᴇᴠᴇɴᴛ ᴄᴏᴍᴍᴀɴᴅꜱ ---</gradient></b>"));
        player.sendMessage(MessageUtil.parse(
                "  <gradient:#FF6B35:#FFD700>→</gradient> <white>/smp event start</white> <dark_gray>-</dark_gray> <gradient:#AAAAAA:#CCCCCC>ᴇɴᴀʙʟᴇ ᴇᴠᴇɴᴛ ᴍᴏᴅᴇ</gradient>"));
        player.sendMessage(MessageUtil.parse(
                "  <gradient:#FF6B35:#FFD700>→</gradient> <white>/smp event stop</white> <dark_gray>-</dark_gray> <gradient:#AAAAAA:#CCCCCC>ᴅɪꜱᴀʙʟᴇ ᴇᴠᴇɴᴛ ᴍᴏᴅᴇ</gradient>"));
        player.sendMessage(MessageUtil.parse(
                "  <gradient:#FF6B35:#FFD700>→</gradient> <white>/smp event wand</white> <dark_gray>-</dark_gray> <gradient:#AAAAAA:#CCCCCC>ɢᴇᴛ ᴀʀᴇɴᴀ ꜱᴇʟᴇᴄᴛɪᴏɴ ᴡᴀɴᴅ</gradient>"));
        player.sendMessage(MessageUtil.parse(
                "  <gradient:#FF6B35:#FFD700>→</gradient> <white>/smp event setpos <1|2></white> <dark_gray>-</dark_gray> <gradient:#AAAAAA:#CCCCCC>ꜱᴇᴛ ꜰɪɢʜᴛᴇʀ ꜱᴘᴀᴡɴ</gradient>"));
        player.sendMessage(MessageUtil.parse(
                "  <gradient:#FF6B35:#FFD700>→</gradient> <white>/smp event kitcreate <name></white> <dark_gray>-</dark_gray> <gradient:#AAAAAA:#CCCCCC>ꜱᴀᴠᴇ ᴋɪᴛ ꜰʀᴏᴍ ɪɴᴠᴇɴᴛᴏʀʏ</gradient>"));
        player.sendMessage(MessageUtil.parse(
                "  <gradient:#FF6B35:#FFD700>→</gradient> <white>/smp event kitdelete <name></white> <dark_gray>-</dark_gray> <gradient:#AAAAAA:#CCCCCC>ᴅᴇʟᴇᴛᴇ ᴀ ᴋɪᴛ</gradient>"));
        player.sendMessage(MessageUtil.parse(
                "  <gradient:#FF6B35:#FFD700>→</gradient> <white>/smp event fight <p1> <p2> <kit></white> <dark_gray>-</dark_gray> <gradient:#AAAAAA:#CCCCCC>ꜱᴛᴀʀᴛ ꜰɪɢʜᴛ</gradient>"));
        player.sendMessage(MessageUtil.parse(
                "  <gradient:#FF6B35:#FFD700>→</gradient> <white>/smp event resetarena</white> <dark_gray>-</dark_gray> <gradient:#AAAAAA:#CCCCCC>ʀᴇꜱᴇᴛ ᴀʀᴇɴᴀ ᴛᴏ ꜱɴᴀᴘꜱʜᴏᴛ</gradient>"));
        player.sendMessage(MessageUtil.parse(
                "  <gradient:#FF6B35:#FFD700>→</gradient> <white>/smp event snapshot</white> <dark_gray>-</dark_gray> <gradient:#AAAAAA:#CCCCCC>ꜱᴀᴠᴇ ᴀʀᴇɴᴀ ꜱɴᴀᴘꜱʜᴏᴛ</gradient>"));
        player.sendMessage(MessageUtil.parse(
                "  <gradient:#FF6B35:#FFD700>→</gradient> <white>/smp event info</white> <dark_gray>-</dark_gray> <gradient:#AAAAAA:#CCCCCC>ᴠɪᴇᴡ ᴇᴠᴇɴᴛ ɪɴꜰᴏ</gradient>"));
        player.sendMessage(MessageUtil.parse(""));
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Tab Completion
    // ─────────────────────────────────────────────────────────────────────────

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender,
                                                @NotNull Command command,
                                                @NotNull String label,
                                                @NotNull String[] args) {
        if (!(sender instanceof Player)) {
            return Collections.emptyList();
        }

        if (args.length == 1) {
            return filterStart(Arrays.asList("edit", "event", "reload"), args[0]);
        }

        if (!args[0].equalsIgnoreCase("event")) {
            return Collections.emptyList();
        }

        if (args.length == 2) {
            return filterStart(Arrays.asList(
                    "start", "stop", "wand", "resetarena", "snapshot",
                    "setpos", "kitcreate", "kitdelete", "fight", "info"
            ), args[1]);
        }

        String eventSub = args[1].toLowerCase();

        // /smp event setpos <1|2>
        if (args.length == 3 && eventSub.equals("setpos")) {
            return filterStart(Arrays.asList("1", "2"), args[2]);
        }

        // /smp event kitdelete <kit>
        if (args.length == 3 && eventSub.equals("kitdelete")) {
            return filterStart(new ArrayList<>(eventManager().getKitNames()), args[2]);
        }

        // /smp event fight <p1>
        if (args.length == 3 && eventSub.equals("fight")) {
            return filterStart(onlineNames(), args[2]);
        }

        // /smp event fight <p1> <p2>
        if (args.length == 4 && eventSub.equals("fight")) {
            return filterStart(onlineNames(), args[3]);
        }

        // /smp event fight <p1> <p2> <kit>
        if (args.length == 5 && eventSub.equals("fight")) {
            return filterStart(new ArrayList<>(eventManager().getKitNames()), args[4]);
        }

        return Collections.emptyList();
    }

    private List<String> filterStart(List<String> options, String prefix) {
        return options.stream()
                .filter(s -> s.toLowerCase().startsWith(prefix.toLowerCase()))
                .collect(Collectors.toList());
    }

    private List<String> onlineNames() {
        return Bukkit.getOnlinePlayers().stream()
                .map(Player::getName)
                .collect(Collectors.toList());
    }
}