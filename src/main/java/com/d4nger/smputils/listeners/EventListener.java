package com.d4nger.smputils.listeners;

import com.d4nger.smputils.SMPUtils;
import com.d4nger.smputils.managers.EventManager;
import com.d4nger.smputils.util.MessageUtil;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;

/**
 * Handles all event-system Bukkit events.
 * Properly handles offline restore, fighter disconnect, boundary, wand.
 * Author: D4NGER
 */
public final class EventListener implements Listener {

    private final SMPUtils plugin;
    private final EventManager eventManager;

    private static final Material WAND_MATERIAL = Material.BLAZE_ROD;
    private static final String WAND_DISPLAY_NAME = "§6§lArena Wand";

    public EventListener(SMPUtils plugin, EventManager eventManager) {
        this.plugin = plugin;
        this.eventManager = eventManager;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Wand Selection
    // ─────────────────────────────────────────────────────────────────────────

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        ItemStack item = event.getItem();

        if (item == null || item.getType() != WAND_MATERIAL) {
            return;
        }
        if (!item.hasItemMeta()) {
            return;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null || !meta.hasDisplayName()) {
            return;
        }
        if (!meta.getDisplayName().equals(WAND_DISPLAY_NAME)) {
            return;
        }

        if (!player.hasPermission("smputils.event")
                && !player.hasPermission("smputils.admin")) {
            return;
        }

        event.setCancelled(true);

        Location clicked = event.getClickedBlock() != null
                ? event.getClickedBlock().getLocation() : null;
        if (clicked == null) {
            return;
        }

        java.util.UUID uuid = player.getUniqueId();
        String prefix = plugin.getConfig().getString("prefix", "");
        String eventPrefix = plugin.getConfig().getString("event.messages.prefix", "");
        String fullPrefix = prefix + eventPrefix + " <dark_gray>»</dark_gray> ";

        if (event.getAction() == Action.LEFT_CLICK_BLOCK) {
            eventManager.setWandPos1(uuid, clicked);

            String msg = plugin.getConfig().getString("event.messages.pos1-set", "")
                    .replace("{x}", String.valueOf(clicked.getBlockX()))
                    .replace("{y}", String.valueOf(clicked.getBlockY()))
                    .replace("{z}", String.valueOf(clicked.getBlockZ()));
            player.sendMessage(MessageUtil.parse(fullPrefix + msg));

            String actionBar = plugin.getConfig().getString(
                    "event.messages.actionbar-pos1", "");
            player.sendActionBar(MessageUtil.parse(actionBar));

            playSoundFromConfig(player, "wand-select");

            if (eventManager.getWandPos2(uuid) != null) {
                confirmArena(player, uuid, fullPrefix);
            }

        } else if (event.getAction() == Action.RIGHT_CLICK_BLOCK) {
            eventManager.setWandPos2(uuid, clicked);

            String msg = plugin.getConfig().getString("event.messages.pos2-set", "")
                    .replace("{x}", String.valueOf(clicked.getBlockX()))
                    .replace("{y}", String.valueOf(clicked.getBlockY()))
                    .replace("{z}", String.valueOf(clicked.getBlockZ()));
            player.sendMessage(MessageUtil.parse(fullPrefix + msg));

            String actionBar = plugin.getConfig().getString(
                    "event.messages.actionbar-pos2", "");
            player.sendActionBar(MessageUtil.parse(actionBar));

            playSoundFromConfig(player, "wand-select");

            if (eventManager.getWandPos1(uuid) != null) {
                confirmArena(player, uuid, fullPrefix);
            }
        }
    }

    private void confirmArena(Player player, java.util.UUID uuid, String fullPrefix) {
        eventManager.confirmWandSelection(uuid);
        String msg = plugin.getConfig().getString("event.messages.arena-confirmed", "");
        player.sendMessage(MessageUtil.parse(fullPrefix + msg));
        playSoundFromConfig(player, "arena-confirmed");
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Arena Boundary Enforcement
    // ─────────────────────────────────────────────────────────────────────────

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBoundaryCheck(PlayerMoveEvent event) {
        if (!eventManager.isEventMode()) {
            return;
        }
        if (!eventManager.isArenaSet()) {
            return;
        }

        Player player = event.getPlayer();
        Location to = event.getTo();
        if (to == null) {
            return;
        }

        // Let pending logins move freely
        if (eventManager.isPendingLoginTeleport(player.getUniqueId())) {
            return;
        }

        boolean isFighter = eventManager.isFighter(player.getUniqueId());
        boolean isSpectator = player.getGameMode() == GameMode.SPECTATOR;

        if (!isFighter && !isSpectator) {
            return;
        }
        if (eventManager.isInsideArena(to)) {
            return;
        }

        Location center = eventManager.getArenaCenter();
        if (center == null) {
            return;
        }

        event.setCancelled(true);

        Location returnLoc = center.clone();
        returnLoc.setYaw(player.getLocation().getYaw());
        returnLoc.setPitch(player.getLocation().getPitch());
        player.teleport(returnLoc);

        String msg = plugin.getConfig().getString("event.messages.boundary-warning", "");
        player.sendActionBar(MessageUtil.parse(msg));
        playSoundFromConfig(player, "boundary-bounce");
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Countdown Freeze
    // ─────────────────────────────────────────────────────────────────────────

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCountdownFreeze(PlayerMoveEvent event) {
        if (!eventManager.isCountdownActive()) {
            return;
        }

        Player player = event.getPlayer();
        if (!eventManager.isFighter(player.getUniqueId())) {
            return;
        }

        Location from = event.getFrom();
        Location to = event.getTo();
        if (to == null) {
            return;
        }

        if (from.getBlockX() == to.getBlockX()
                && from.getBlockY() == to.getBlockY()
                && from.getBlockZ() == to.getBlockZ()) {
            return;
        }

        event.setCancelled(true);
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Fighter Death
    // ─────────────────────────────────────────────────────────────────────────

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player died = event.getEntity();
        if (!eventManager.isFightActive()) {
            return;
        }
        if (!eventManager.isFighter(died.getUniqueId())) {
            return;
        }

        event.getDrops().clear();
        event.setDroppedExp(0);
        event.setDeathMessage(null);

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (died.isDead()) {
                died.spigot().respawn();
            }
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                eventManager.handleFighterDeath(died);
            }, 2L);
        }, 1L);
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Player Join — Arena Teleport with nLogin Delay + Offline Restore
    // ─────────────────────────────────────────────────────────────────────────

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        eventManager.handlePlayerJoin(event.getPlayer());
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Player Quit — Fighter Disconnect + Tracking
    // ─────────────────────────────────────────────────────────────────────────

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();

        // If fighter disconnects during fight, other player wins
        if (eventManager.isFighter(player.getUniqueId())
                && (eventManager.isFightActive() || eventManager.isCountdownActive())) {
            eventManager.handleFighterDisconnect(player);
        }

        eventManager.handlePlayerQuit(player);
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Spectator Protection
    // ─────────────────────────────────────────────────────────────────────────

    @EventHandler(priority = EventPriority.HIGH)
    public void onSpectatorInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (player.getGameMode() != GameMode.SPECTATOR) {
            return;
        }
        if (!eventManager.isEventMode()) {
            return;
        }

        ItemStack item = event.getItem();
        if (item != null && item.getType() == WAND_MATERIAL && item.hasItemMeta()) {
            ItemMeta meta = item.getItemMeta();
            if (meta != null && WAND_DISPLAY_NAME.equals(meta.getDisplayName())) {
                return;
            }
        }

        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onSpectatorDamage(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player damager)) {
            return;
        }
        if (damager.getGameMode() == GameMode.SPECTATOR && eventManager.isEventMode()) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSpectatorTeleport(PlayerTeleportEvent event) {
        if (!eventManager.isEventMode()) {
            return;
        }

        Player player = event.getPlayer();
        if (player.getGameMode() != GameMode.SPECTATOR) {
            return;
        }
        if (eventManager.isFighter(player.getUniqueId())) {
            return;
        }

        if (event.getCause() == PlayerTeleportEvent.TeleportCause.SPECTATE) {
            Location to = event.getTo();
            if (to != null && !eventManager.isInsideArena(to)) {
                event.setCancelled(true);
                String msg = plugin.getConfig().getString(
                        "event.messages.boundary-warning", "");
                player.sendActionBar(MessageUtil.parse(msg));
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Wand Item Factory
    // ─────────────────────────────────────────────────────────────────────────

    public static ItemStack createWand() {
        ItemStack wand = new ItemStack(WAND_MATERIAL);
        ItemMeta meta = wand.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(WAND_DISPLAY_NAME);
            meta.setLore(Arrays.asList(
                    "§7Left-click §e→ §7Set Position 1",
                    "§7Right-click §e→ §7Set Position 2",
                    "",
                    "§6Event Arena Selection Wand"
            ));
            wand.setItemMeta(meta);
        }
        return wand;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Sound Helper
    // ─────────────────────────────────────────────────────────────────────────

    private void playSoundFromConfig(Player player, String key) {
        try {
            String soundName = plugin.getConfig().getString(
                    "event.sounds." + key, "UI_BUTTON_CLICK");
            Sound sound = Sound.valueOf(soundName);
            player.playSound(player.getLocation(), sound, 1f, 1f);
        } catch (IllegalArgumentException ignored) {
        }
    }
}