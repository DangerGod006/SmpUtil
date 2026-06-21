package com.d4nger.smputils;

import com.d4nger.smputils.commands.*;
import com.d4nger.smputils.listeners.*;
import com.d4nger.smputils.managers.*;
import com.d4nger.smputils.util.MessageUtil;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;
import java.util.logging.Level;

public final class SMPUtils extends JavaPlugin {

    private static SMPUtils instance;

    private RecipeManager recipeManager;
    private SpawnManager spawnManager;
    private TeleportManager teleportManager;
    private ReminderManager reminderManager;
    private BackManager backManager;
    private PlayerStateManager playerStateManager;
    private EventManager eventManager;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();
        MessageUtil.init(this);

        // ── Init managers ─────────────────────────────────────────────────────
        this.recipeManager = new RecipeManager(this);
        this.spawnManager = new SpawnManager(this);
        this.teleportManager = new TeleportManager(this);
        this.reminderManager = new ReminderManager(this);
        this.backManager = new BackManager(this);
        this.playerStateManager = new PlayerStateManager(this);
        this.eventManager = new EventManager(this, playerStateManager);

        recipeManager.registerAllRecipes();

        registerCommands();
        registerListeners();

        getLogger().log(Level.INFO,
                "SMPUtils v{0} enabled successfully! Author: D4NGER",
                getDescription().getVersion());
    }

    @Override
    public void onDisable() {
        if (reminderManager != null) {
            reminderManager.shutdown();
        }
        if (teleportManager != null) {
            teleportManager.cancelAll();
        }
        if (backManager != null) {
            backManager.clearAll();
        }
        if (spawnManager != null) {
            spawnManager.save();
        }
        if (eventManager != null) {
            eventManager.shutdown();
        }
        if (playerStateManager != null) {
            playerStateManager.save();
        }

        getLogger().info("SMPUtils disabled.");
        instance = null;
    }

    private void registerCommands() {
        Objects.requireNonNull(getCommand("recipe")).setExecutor(new RecipeCommand(this));
        Objects.requireNonNull(getCommand("setspawn")).setExecutor(new SetSpawnCommand(this));
        Objects.requireNonNull(getCommand("spawn")).setExecutor(new SpawnCommand(this));
        Objects.requireNonNull(getCommand("back")).setExecutor(new BackCommand(this));

        SmpCommand smpCommand = new SmpCommand(this);
        Objects.requireNonNull(getCommand("smp")).setExecutor(smpCommand);
        Objects.requireNonNull(getCommand("smp")).setTabCompleter(smpCommand);
    }

    private void registerListeners() {
        getServer().getPluginManager().registerEvents(new GUIListener(this), this);
        getServer().getPluginManager().registerEvents(new PlayerMoveListener(this), this);
        getServer().getPluginManager().registerEvents(new JoinReminderListener(this), this);
        getServer().getPluginManager().registerEvents(new DeathListener(this), this);
        getServer().getPluginManager().registerEvents(new EventListener(this, eventManager), this);
    }

    // ── Getters ───────────────────────────────────────────────────────────────

    public static SMPUtils getInstance() { return instance; }
    public RecipeManager getRecipeManager() { return recipeManager; }
    public SpawnManager getSpawnManager() { return spawnManager; }
    public TeleportManager getTeleportManager() { return teleportManager; }
    public ReminderManager getReminderManager() { return reminderManager; }
    public BackManager getBackManager() { return backManager; }
    public EventManager getEventManager() { return eventManager; }
    public PlayerStateManager getPlayerStateManager() { return playerStateManager; }

    public void reloadPlugin() {
        reloadConfig();
        MessageUtil.init(this);
        recipeManager.reloadRecipesFile();
        recipeManager.unregisterAllRecipes();
        recipeManager.registerAllRecipes();
        spawnManager.reload();
        reminderManager.reload();
    }
}