package com.d4nger.smputils.managers;

import com.d4nger.smputils.SMPUtils;
import com.d4nger.smputils.util.MessageUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.time.Duration;
import java.util.*;
import java.util.logging.Level;

/**
 * Core Event Manager — arena, kits, fights, location tracking, nLogin integration.
 * All countdown/fight/winner sounds & titles broadcast to ALL players.
 * Author: D4NGER
 */
public final class EventManager {

    private final SMPUtils plugin;
    private final PlayerStateManager playerStateManager;

    private final File eventFile;
    private FileConfiguration eventConfig;

    // ── Arena ─────────────────────────────────────────────────────────────────
    private Location pos1;
    private Location pos2;
    private Location arenaCenter;

    // ── Spawn positions ───────────────────────────────────────────────────────
    private Location spawnPos1;
    private Location spawnPos2;

    // ── Arena snapshot ────────────────────────────────────────────────────────
    private final Map<String, BlockData> arenaSnapshot = new LinkedHashMap<>();

    // ── Fight state ───────────────────────────────────────────────────────────
    private boolean fightActive = false;
    private boolean countdownActive = false;
    private UUID fighter1UUID;
    private UUID fighter2UUID;
    private BukkitTask countdownTask;
    private long lastFightEndTime = 0;

    // ── Event mode ────────────────────────────────────────────────────────────
    private boolean eventMode = false;

    // ── Wand selections ───────────────────────────────────────────────────────
    private final Map<UUID, Location> wandPos1 = new HashMap<>();
    private final Map<UUID, Location> wandPos2 = new HashMap<>();

    // ── Pending nLogin teleports ──────────────────────────────────────────────
    private final Set<UUID> pendingLoginTeleports = new HashSet<>();

    public EventManager(SMPUtils plugin, PlayerStateManager playerStateManager) {
        this.plugin = plugin;
        this.playerStateManager = playerStateManager;
        this.eventFile = new File(plugin.getDataFolder(), "event.yml");
        loadEventConfig();
        loadFromConfig();
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Config I/O
    // ─────────────────────────────────────────────────────────────────────────

    private void loadEventConfig() {
        if (!eventFile.exists()) {
            try {
                eventFile.getParentFile().mkdirs();
                eventFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().log(Level.SEVERE, "Cannot create event.yml", e);
            }
        }
        eventConfig = YamlConfiguration.loadConfiguration(eventFile);
    }

    private void saveEventConfig() {
        try {
            eventConfig.save(eventFile);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Cannot save event.yml", e);
        }
    }

    private void loadFromConfig() {
        if (eventConfig.contains("arena.pos1")) {
            pos1 = (Location) eventConfig.get("arena.pos1");
        }
        if (eventConfig.contains("arena.pos2")) {
            pos2 = (Location) eventConfig.get("arena.pos2");
        }
        if (pos1 != null && pos2 != null) {
            computeCenter();
        }

        if (eventConfig.contains("arena.spawn1")) {
            spawnPos1 = (Location) eventConfig.get("arena.spawn1");
        }
        if (eventConfig.contains("arena.spawn2")) {
            spawnPos2 = (Location) eventConfig.get("arena.spawn2");
        }

        eventMode = eventConfig.getBoolean("event-mode", false);
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Config Helpers
    // ─────────────────────────────────────────────────────────────────────────

    private String getEventMessage(String key) {
        return plugin.getConfig().getString("event.messages." + key,
                "<red>Missing: event.messages." + key + "</red>");
    }

    private String getEventPrefix() {
        return plugin.getConfig().getString("event.messages.prefix",
                "<b><gradient:#FF6B35:#FFD700>ᴇᴠᴇɴᴛ</gradient></b>");
    }

    private String getEventSound(String key) {
        return plugin.getConfig().getString("event.sounds." + key, "UI_BUTTON_CLICK");
    }

    private int getCountdownSeconds() {
        return plugin.getConfig().getInt("event.countdown-seconds", 10);
    }

    private int getFightCooldownSeconds() {
        return plugin.getConfig().getInt("event.fight-cooldown-seconds", 30);
    }

    private int getLoginTeleportDelay() {
        return plugin.getConfig().getInt("event.login-teleport-delay-seconds", 45);
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Message Sending — Single Player
    // ─────────────────────────────────────────────────────────────────────────

    private void sendPrefixed(Player player, String miniMsg) {
        String prefix = plugin.getConfig().getString("prefix",
                "<b><color:#FF0000>sᴍᴘ</color></b> <dark_gray>»</dark_gray> ");
        String eventPfx = getEventPrefix();
        player.sendMessage(MessageUtil.parse(
                prefix + eventPfx + " <dark_gray>»</dark_gray> " + miniMsg));
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Message Sending — ALL Players (Broadcast)
    // ─────────────────────────────────────────────────────────────────────────

    private void broadcastPrefixed(String miniMsg) {
        String prefix = plugin.getConfig().getString("prefix",
                "<b><color:#FF0000>sᴍᴘ</color></b> <dark_gray>»</dark_gray> ");
        String eventPfx = getEventPrefix();
        Component component = MessageUtil.parse(
                prefix + eventPfx + " <dark_gray>»</dark_gray> " + miniMsg);
        for (Player online : Bukkit.getOnlinePlayers()) {
            online.sendMessage(component);
        }
        Bukkit.getConsoleSender().sendMessage(
                MessageUtil.parse(prefix + eventPfx + " " + miniMsg));
    }

    private void sendActionBar(Player player, String miniMsg) {
        player.sendActionBar(MessageUtil.parse(miniMsg));
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Title — Single Player
    // ─────────────────────────────────────────────────────────────────────────

    private void sendTitle(Player player, String titleMsg, String subtitleMsg,
                           int fadeIn, int stay, int fadeOut) {
        Component title = MessageUtil.parse(titleMsg);
        Component subtitle = MessageUtil.parse(subtitleMsg);
        player.showTitle(Title.title(title, subtitle,
                Title.Times.times(
                        Duration.ofMillis(fadeIn * 50L),
                        Duration.ofMillis(stay * 50L),
                        Duration.ofMillis(fadeOut * 50L)
                )));
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Title — ALL Players
    // ─────────────────────────────────────────────────────────────────────────

    private void sendTitleAll(String titleMsg, String subtitleMsg,
                              int fadeIn, int stay, int fadeOut) {
        Component title = MessageUtil.parse(titleMsg);
        Component subtitle = MessageUtil.parse(subtitleMsg);
        Title.Times times = Title.Times.times(
                Duration.ofMillis(fadeIn * 50L),
                Duration.ofMillis(stay * 50L),
                Duration.ofMillis(fadeOut * 50L));
        Title fullTitle = Title.title(title, subtitle, times);

        for (Player online : Bukkit.getOnlinePlayers()) {
            online.showTitle(fullTitle);
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Sound — Single Player
    // ─────────────────────────────────────────────────────────────────────────

    private void playSound(Player player, String soundKey) {
        try {
            Sound sound = Sound.valueOf(getEventSound(soundKey));
            player.playSound(player.getLocation(), sound, 1f, 1f);
        } catch (IllegalArgumentException ignored) {
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Sound — ALL Players
    // ─────────────────────────────────────────────────────────────────────────

    private void playSoundAll(String soundKey) {
        try {
            Sound sound = Sound.valueOf(getEventSound(soundKey));
            for (Player p : Bukkit.getOnlinePlayers()) {
                p.playSound(p.getLocation(), sound, 1f, 1f);
            }
        } catch (IllegalArgumentException ignored) {
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Event Mode
    // ─────────────────────────────────────────────────────────────────────────

    public boolean isEventMode() {
        return eventMode;
    }

    public void startEvent() {
        if (!isArenaSet()) {
            return;
        }

        eventMode = true;
        eventConfig.set("event-mode", true);
        saveEventConfig();

        for (Player online : Bukkit.getOnlinePlayers()) {
            playerStateManager.saveLastLocation(online);
            online.setGameMode(GameMode.SPECTATOR);
            if (arenaCenter != null) {
                online.teleport(arenaCenter);
            }
            sendPrefixed(online, getEventMessage("teleported-to-arena"));
        }

        broadcastPrefixed(getEventMessage("event-started"));
        playSoundAll("event-start");
    }

    public void stopEvent() {
        eventMode = false;
        eventConfig.set("event-mode", false);
        saveEventConfig();

        if (fightActive || countdownActive) {
            forceEndFight();
        }

        for (Player online : Bukkit.getOnlinePlayers()) {
            restorePlayerFromEvent(online);
        }

        broadcastPrefixed(getEventMessage("event-stopped"));
        playSoundAll("event-stop");

        pendingLoginTeleports.clear();
    }

    private void restorePlayerFromEvent(Player player) {
        player.setGameMode(GameMode.SURVIVAL);

        if (playerStateManager.hasState(player.getUniqueId())) {
            playerStateManager.restoreState(player);
        }

        Location lastLoc = playerStateManager.getLastLocation(player.getUniqueId());
        if (lastLoc != null) {
            player.teleport(lastLoc);
            playerStateManager.removeLastLocation(player.getUniqueId());
        }

        resetPlayerStats(player);
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Player Join / Quit
    // ─────────────────────────────────────────────────────────────────────────

    public void handlePlayerJoin(Player player) {
        UUID uuid = player.getUniqueId();

        // CASE: Event OFF but player has saved location (left during event)
        if (!eventMode && playerStateManager.hasLastLocation(uuid)) {
            pendingLoginTeleports.add(uuid);

            int delayTicks = getLoginTeleportDelay() * 20;

            new BukkitRunnable() {
                @Override
                public void run() {
                    Player p = Bukkit.getPlayer(uuid);
                    if (p == null || !p.isOnline()) {
                        pendingLoginTeleports.remove(uuid);
                        return;
                    }

                    pendingLoginTeleports.remove(uuid);

                    if (eventMode) {
                        handleEventActiveJoin(p);
                        return;
                    }

                    restorePlayerFromEvent(p);
                    sendPrefixed(p, getEventMessage("event-ended-offline"));
                    playSound(p, "event-stop");
                }
            }.runTaskLater(plugin, delayTicks);

            return;
        }

        // CASE: Event ACTIVE
        if (eventMode) {
            handleEventActiveJoin(player);
        }
    }

    private void handleEventActiveJoin(Player player) {
        if (!isArenaSet()) {
            return;
        }

        UUID uuid = player.getUniqueId();

        if (!playerStateManager.hasLastLocation(uuid)) {
            playerStateManager.saveLastLocation(player);
        }

        pendingLoginTeleports.add(uuid);

        int delayTicks = getLoginTeleportDelay() * 20;

        new BukkitRunnable() {
            @Override
            public void run() {
                Player p = Bukkit.getPlayer(uuid);
                if (p == null || !p.isOnline()) {
                    pendingLoginTeleports.remove(uuid);
                    return;
                }

                pendingLoginTeleports.remove(uuid);

                if (!eventMode) {
                    restorePlayerFromEvent(p);
                    sendPrefixed(p, getEventMessage("event-ended-waiting"));
                    playSound(p, "event-stop");
                    return;
                }

                p.setGameMode(GameMode.SPECTATOR);
                if (arenaCenter != null) {
                    p.teleport(arenaCenter);
                }
                sendPrefixed(p, getEventMessage("teleported-to-arena"));
                playSound(p, "event-start");
            }
        }.runTaskLater(plugin, delayTicks);
    }

    public void handlePlayerQuit(Player player) {
        pendingLoginTeleports.remove(player.getUniqueId());
    }

    public boolean isPendingLoginTeleport(UUID uuid) {
        return pendingLoginTeleports.contains(uuid);
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Wand System
    // ─────────────────────────────────────────────────────────────────────────

    public void setWandPos1(UUID uuid, Location loc) {
        wandPos1.put(uuid, loc);
    }

    public void setWandPos2(UUID uuid, Location loc) {
        wandPos2.put(uuid, loc);
    }

    public Location getWandPos1(UUID uuid) {
        return wandPos1.get(uuid);
    }

    public Location getWandPos2(UUID uuid) {
        return wandPos2.get(uuid);
    }

    public boolean hasWandSelection(UUID uuid) {
        return wandPos1.containsKey(uuid) && wandPos2.containsKey(uuid);
    }

    public void confirmWandSelection(UUID uuid) {
        pos1 = wandPos1.get(uuid);
        pos2 = wandPos2.get(uuid);
        computeCenter();

        eventConfig.set("arena.pos1", pos1);
        eventConfig.set("arena.pos2", pos2);
        saveEventConfig();

        takeSnapshot();
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Arena Geometry
    // ─────────────────────────────────────────────────────────────────────────

    private void computeCenter() {
        if (pos1 == null || pos2 == null) {
            return;
        }
        double cx = (pos1.getX() + pos2.getX()) / 2.0;
        double cy = (pos1.getY() + pos2.getY()) / 2.0;
        double cz = (pos1.getZ() + pos2.getZ()) / 2.0;
        arenaCenter = new Location(pos1.getWorld(), cx, cy + 1, cz);
    }

    public boolean isInsideArena(Location loc) {
        if (pos1 == null || pos2 == null) {
            return true;
        }
        if (loc.getWorld() == null || !loc.getWorld().equals(pos1.getWorld())) {
            return false;
        }

        double minX = Math.min(pos1.getX(), pos2.getX());
        double maxX = Math.max(pos1.getX(), pos2.getX()) + 1;
        double minY = Math.min(pos1.getY(), pos2.getY());
        double maxY = Math.max(pos1.getY(), pos2.getY()) + 1;
        double minZ = Math.min(pos1.getZ(), pos2.getZ());
        double maxZ = Math.max(pos1.getZ(), pos2.getZ()) + 1;

        return loc.getX() >= minX && loc.getX() <= maxX
                && loc.getY() >= minY && loc.getY() <= maxY
                && loc.getZ() >= minZ && loc.getZ() <= maxZ;
    }

    public Location getArenaCenter() {
        return arenaCenter;
    }

    public Location getPos1() {
        return pos1;
    }

    public Location getPos2() {
        return pos2;
    }

    public boolean isArenaSet() {
        return pos1 != null && pos2 != null;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Spawn Positions
    // ─────────────────────────────────────────────────────────────────────────

    public void setSpawnPos(int index, Location loc) {
        if (index == 1) {
            spawnPos1 = loc;
            eventConfig.set("arena.spawn1", loc);
        } else {
            spawnPos2 = loc;
            eventConfig.set("arena.spawn2", loc);
        }
        saveEventConfig();
    }

    public Location getSpawnPos1() {
        return spawnPos1;
    }

    public Location getSpawnPos2() {
        return spawnPos2;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Snapshot System
    // ─────────────────────────────────────────────────────────────────────────

    public void takeSnapshot() {
        if (pos1 == null || pos2 == null) {
            return;
        }
        arenaSnapshot.clear();

        World world = pos1.getWorld();
        int minX = Math.min(pos1.getBlockX(), pos2.getBlockX());
        int maxX = Math.max(pos1.getBlockX(), pos2.getBlockX());
        int minY = Math.min(pos1.getBlockY(), pos2.getBlockY());
        int maxY = Math.max(pos1.getBlockY(), pos2.getBlockY());
        int minZ = Math.min(pos1.getBlockZ(), pos2.getBlockZ());
        int maxZ = Math.max(pos1.getBlockZ(), pos2.getBlockZ());

        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    Block block = world.getBlockAt(x, y, z);
                    arenaSnapshot.put(x + "," + y + "," + z, block.getBlockData().clone());
                }
            }
        }
        plugin.getLogger().info("[Event] Arena snapshot taken. Blocks: " + arenaSnapshot.size());
    }

    public void resetArena() {
        if (arenaSnapshot.isEmpty()) {
            plugin.getLogger().warning("[Event] No snapshot available!");
            return;
        }

        World world = pos1.getWorld();
        for (Map.Entry<String, BlockData> entry : arenaSnapshot.entrySet()) {
            String[] parts = entry.getKey().split(",");
            int x = Integer.parseInt(parts[0]);
            int y = Integer.parseInt(parts[1]);
            int z = Integer.parseInt(parts[2]);
            world.getBlockAt(x, y, z).setBlockData(entry.getValue().clone(), false);
        }
        clearArenaDrops();
    }

    private void clearArenaDrops() {
        if (pos1 == null || pos2 == null) {
            return;
        }
        pos1.getWorld().getEntitiesByClass(Item.class).stream()
                .filter(item -> isInsideArena(item.getLocation()))
                .forEach(Item::remove);
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Kit System
    // ─────────────────────────────────────────────────────────────────────────

    public void saveKit(String name, Player player) {
        String path = "kits." + name.toLowerCase();
        eventConfig.set(path + ".inventory",
                Arrays.asList(player.getInventory().getContents()));
        eventConfig.set(path + ".armor",
                Arrays.asList(player.getInventory().getArmorContents()));
        eventConfig.set(path + ".offhand",
                player.getInventory().getItemInOffHand());
        saveEventConfig();
    }

    public void deleteKit(String name) {
        eventConfig.set("kits." + name.toLowerCase(), null);
        saveEventConfig();
    }

    public boolean kitExists(String name) {
        return eventConfig.contains("kits." + name.toLowerCase());
    }

    public Set<String> getKitNames() {
        if (!eventConfig.contains("kits")) {
            return Collections.emptySet();
        }
        var section = eventConfig.getConfigurationSection("kits");
        return section != null ? section.getKeys(false) : Collections.emptySet();
    }

    @SuppressWarnings("unchecked")
    private void applyKit(String name, Player player) {
        String path = "kits." + name.toLowerCase();
        player.getInventory().clear();

        List<ItemStack> inv = (List<ItemStack>) eventConfig.getList(
                path + ".inventory", Collections.emptyList());
        List<ItemStack> armor = (List<ItemStack>) eventConfig.getList(
                path + ".armor", Collections.emptyList());
        ItemStack offhand = eventConfig.getItemStack(path + ".offhand");

        player.getInventory().setContents(inv.toArray(new ItemStack[0]));
        player.getInventory().setArmorContents(armor.toArray(new ItemStack[0]));
        if (offhand != null) {
            player.getInventory().setItemInOffHand(offhand);
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Fight System
    // ─────────────────────────────────────────────────────────────────────────

    public boolean isFightActive() {
        return fightActive;
    }

    public boolean isCountdownActive() {
        return countdownActive;
    }

    public UUID getFighter1UUID() {
        return fighter1UUID;
    }

    public UUID getFighter2UUID() {
        return fighter2UUID;
    }

    public boolean isFighter(UUID uuid) {
        return uuid != null && (uuid.equals(fighter1UUID) || uuid.equals(fighter2UUID));
    }

    public String startFight(Player p1, Player p2, String kitName) {
        if (fightActive || countdownActive) {
            return "fight-active";
        }
        if (!isArenaSet()) {
            return "arena-not-set";
        }
        if (spawnPos1 == null || spawnPos2 == null) {
            return "spawn-pos-not-set";
        }
        if (!kitExists(kitName)) {
            return "kit-not-found";
        }

        long now = System.currentTimeMillis();
        long cooldownMs = getFightCooldownSeconds() * 1000L;
        if (now - lastFightEndTime < cooldownMs) {
            return "fight-cooldown";
        }

        fighter1UUID = p1.getUniqueId();
        fighter2UUID = p2.getUniqueId();

        playerStateManager.saveState(p1);
        playerStateManager.saveState(p2);

        p1.setGameMode(GameMode.ADVENTURE);
        p2.setGameMode(GameMode.ADVENTURE);
        p1.teleport(spawnPos1);
        p2.teleport(spawnPos2);

        applyKit(kitName, p1);
        applyKit(kitName, p2);

        resetPlayerStats(p1);
        resetPlayerStats(p2);

        countdownActive = true;
        fightActive = false;

        // ── Broadcast fight announcement to ALL ──────────────────────────────
        broadcastPrefixed(getEventMessage("fight-starting")
                .replace("{player1}", p1.getName())
                .replace("{player2}", p2.getName())
                .replace("{kit}", kitName));
        playSoundAll("event-start");

        startCountdown();
        return null;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Countdown — ALL players see titles & hear sounds
    // ─────────────────────────────────────────────────────────────────────────

    private void startCountdown() {
        final int totalSeconds = getCountdownSeconds();
        final int[] seconds = {totalSeconds};

        countdownTask = new BukkitRunnable() {
            @Override
            public void run() {
                Player f1 = Bukkit.getPlayer(fighter1UUID);
                Player f2 = Bukkit.getPlayer(fighter2UUID);

                if (f1 == null || f2 == null || !f1.isOnline() || !f2.isOnline()) {
                    cancel();
                    forceEndFight();
                    return;
                }

                if (seconds[0] > 0) {
                    // ── Title to ALL players ──────────────────────────────────
                    String title = getEventMessage("countdown-title")
                            .replace("{seconds}", String.valueOf(seconds[0]));
                    String subtitle = getEventMessage("countdown-subtitle");

                    sendTitleAll(title, subtitle, 0, 25, 5);

                    // ── Sound to ALL players ─────────────────────────────────
                    playSoundAll("countdown-tick");

                    // ── Freeze fighters at their positions ───────────────────
                    f1.teleport(spawnPos1);
                    f2.teleport(spawnPos2);
                    resetPlayerStats(f1);
                    resetPlayerStats(f2);

                    seconds[0]--;

                } else {
                    // ── FIGHT! ───────────────────────────────────────────────
                    countdownActive = false;
                    fightActive = true;
                    cancel();

                    String fightTitle = getEventMessage("fight-title");
                    String fightSubtitle = getEventMessage("fight-subtitle");

                    // ── Title to ALL players ──────────────────────────────────
                    sendTitleAll(fightTitle, fightSubtitle, 0, 40, 10);

                    // ── Sound to ALL players ─────────────────────────────────
                    playSoundAll("countdown-go");

                    // ── Chat broadcast to ALL ────────────────────────────────
                    broadcastPrefixed(getEventMessage("fight-started")
                            .replace("{player1}", f1.getName())
                            .replace("{player2}", f2.getName()));
                }
            }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Fight Death & End
    // ─────────────────────────────────────────────────────────────────────────

    public void handleFighterDeath(Player died) {
        if (!fightActive) {
            return;
        }

        UUID winnerUUID = died.getUniqueId().equals(fighter1UUID)
                ? fighter2UUID : fighter1UUID;
        Player winner = Bukkit.getPlayer(winnerUUID);

        endFight(winner, died);
    }

    public void handleFighterDisconnect(Player disconnected) {
        if (!fightActive && !countdownActive) {
            return;
        }
        if (!isFighter(disconnected.getUniqueId())) {
            return;
        }

        UUID winnerUUID = disconnected.getUniqueId().equals(fighter1UUID)
                ? fighter2UUID : fighter1UUID;
        Player winner = Bukkit.getPlayer(winnerUUID);

        if (winner != null && winner.isOnline()) {
            endFight(winner, disconnected);
        } else {
            forceEndFight();
        }
    }

    private void endFight(Player winner, Player loser) {
        fightActive = false;
        countdownActive = false;
        lastFightEndTime = System.currentTimeMillis();

        if (countdownTask != null) {
            countdownTask.cancel();
            countdownTask = null;
        }

        String winnerName = winner != null ? winner.getName() : "Unknown";

        // ── Chat broadcast to ALL ────────────────────────────────────────────
        broadcastPrefixed(getEventMessage("fight-winner")
                .replace("{winner}", winnerName));

        // ── Title to ALL players ─────────────────────────────────────────────
        String winTitle = getEventMessage("winner-title");
        String winSub = getEventMessage("winner-subtitle")
                .replace("{winner}", winnerName);
        sendTitleAll(winTitle, winSub, 10, 80, 20);

        // ── Sound to ALL players ─────────────────────────────────────────────
        playSoundAll("fight-winner");

        // Delayed restore
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            restoreAfterFight(winner);
            restoreAfterFight(loser);

            clearArenaDrops();
            resetArena();

            fighter1UUID = null;
            fighter2UUID = null;
        }, 60L);
    }

    private void forceEndFight() {
        fightActive = false;
        countdownActive = false;

        if (countdownTask != null) {
            countdownTask.cancel();
            countdownTask = null;
        }

        Player f1 = fighter1UUID != null ? Bukkit.getPlayer(fighter1UUID) : null;
        Player f2 = fighter2UUID != null ? Bukkit.getPlayer(fighter2UUID) : null;

        restoreAfterFight(f1);
        restoreAfterFight(f2);

        clearArenaDrops();
        if (!arenaSnapshot.isEmpty()) {
            resetArena();
        }

        // ── Broadcast to ALL ─────────────────────────────────────────────────
        broadcastPrefixed(getEventMessage("fighter-disconnected"));
        playSoundAll("event-stop");

        fighter1UUID = null;
        fighter2UUID = null;
    }

    private void restoreAfterFight(Player player) {
        if (player == null || !player.isOnline()) {
            return;
        }

        player.getInventory().clear();

        if (playerStateManager.hasState(player.getUniqueId())) {
            playerStateManager.restoreState(player);
        }

        resetPlayerStats(player);

        if (eventMode) {
            player.setGameMode(GameMode.SPECTATOR);
            if (arenaCenter != null) {
                player.teleport(arenaCenter);
            }
        } else {
            player.setGameMode(GameMode.SURVIVAL);
            Location lastLoc = playerStateManager.getLastLocation(player.getUniqueId());
            if (lastLoc != null) {
                player.teleport(lastLoc);
                playerStateManager.removeLastLocation(player.getUniqueId());
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Utility
    // ─────────────────────────────────────────────────────────────────────────

    private void resetPlayerStats(Player player) {
        player.setHealth(player.getMaxHealth());
        player.setFoodLevel(20);
        player.setSaturation(20f);
        player.setFireTicks(0);
        player.getActivePotionEffects().forEach(e -> player.removePotionEffect(e.getType()));
    }

    public void shutdown() {
        if (countdownTask != null) {
            countdownTask.cancel();
        }
        saveEventConfig();
    }
}