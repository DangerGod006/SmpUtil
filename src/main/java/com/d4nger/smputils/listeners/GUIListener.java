package com.d4nger.smputils.listeners;

import com.d4nger.smputils.SMPUtils;
import com.d4nger.smputils.gui.*;
import com.d4nger.smputils.util.MessageUtil;
import com.d4nger.smputils.util.SoundUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

public final class GUIListener implements Listener {

    private final SMPUtils plugin;

    public GUIListener(SMPUtils plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        InventoryHolder holder = event.getInventory().getHolder();

        if (holder instanceof RecipeListGUI gui) {
            event.setCancelled(true);
            handleRecipeListClick(player, gui, event.getRawSlot());
            return;
        }

        if (holder instanceof RecipeViewGUI gui) {
            event.setCancelled(true);
            handleRecipeViewClick(player, event.getRawSlot());
            return;
        }

        if (holder instanceof RecipeEditGUI gui) {
            event.setCancelled(true);
            handleRecipeEditClick(player, gui, event.getRawSlot(), event.getClick());
            return;
        }

        if (holder instanceof RecipeSettingsGUI gui) {
            event.setCancelled(true);
            handleRecipeSettingsClick(player, gui, event.getRawSlot(), event.getClick());
            return;
        }

        if (holder instanceof RecipeGridEditGUI gui) {
            event.setCancelled(true);
            handleRecipeGridEditClick(player, gui, event.getRawSlot(), event.getClick());
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInventoryDrag(InventoryDragEvent event) {
        InventoryHolder holder = event.getInventory().getHolder();
        if (holder instanceof RecipeListGUI || holder instanceof RecipeViewGUI
                || holder instanceof RecipeEditGUI || holder instanceof RecipeSettingsGUI
                || holder instanceof RecipeGridEditGUI) {
            event.setCancelled(true);
        }
    }

    // ═══════════════════════════════════════
    //  RECIPE LIST GUI
    // ═══════════════════════════════════════

    private void handleRecipeListClick(Player player, RecipeListGUI gui, int slot) {
        // Close button
        if (slot == RecipeListGUI.CLOSE_SLOT) {
            String sound = plugin.getConfig().getString("recipes.sounds.close-button", "BLOCK_CHEST_CLOSE");
            SoundUtil.play(player, sound, 0.8f, 1.0f);
            player.closeInventory();
            return;
        }

        // Recipe item click
        String recipeId = gui.getRecipeIdForSlot(slot);
        if (recipeId != null) {
            if (!gui.isRecipeEnabled(recipeId)) {
                SoundUtil.play(player, "ENTITY_VILLAGER_NO", 0.7f, 1.0f);
                player.sendMessage(MessageUtil.prefixed("<red>ᴛʜɪꜱ ʀᴇᴄɪᴘᴇ ɪꜱ ᴄᴜʀʀᴇɴᴛʟʏ ᴅɪꜱᴀʙʟᴇᴅ!</red>"));
                return;
            }
            String sound = plugin.getConfig().getString("recipes.sounds.item-click", "UI_BUTTON_CLICK");
            SoundUtil.play(player, sound, 0.7f, 1.2f);
            RecipeViewGUI viewGUI = new RecipeViewGUI(plugin, recipeId);
            viewGUI.open(player);
        }
    }

    // ═══════════════════════════════════════
    //  RECIPE VIEW GUI
    // ═══════════════════════════════════════

    private void handleRecipeViewClick(Player player, int slot) {
        if (slot == RecipeViewGUI.BACK_SLOT) {
            String sound = plugin.getConfig().getString("recipes.sounds.back-button", "UI_BUTTON_CLICK");
            SoundUtil.play(player, sound, 0.7f, 1.0f);
            new RecipeListGUI(plugin).open(player);
            return;
        }
        if (slot == RecipeViewGUI.CLOSE_SLOT) {
            String sound = plugin.getConfig().getString("recipes.sounds.close-button", "BLOCK_CHEST_CLOSE");
            SoundUtil.play(player, sound, 0.8f, 1.0f);
            player.closeInventory();
        }
    }

    // ═══════════════════════════════════════
    //  RECIPE EDIT GUI
    // ═══════════════════════════════════════

    private void handleRecipeEditClick(Player player, RecipeEditGUI gui, int slot, ClickType click) {
        if (slot == RecipeEditGUI.CLOSE_SLOT) {
            SoundUtil.play(player, "BLOCK_CHEST_CLOSE", 0.8f, 1.0f);
            player.closeInventory();
            return;
        }

        if (slot == RecipeEditGUI.SAVE_SLOT) {
            plugin.reloadPlugin();
            SoundUtil.play(player, "ENTITY_PLAYER_LEVELUP", 0.8f, 1.0f);
            player.sendMessage(MessageUtil.prefixed(
                    plugin.getConfig().getString("messages.config-reloaded",
                            "<gradient:#58FF00:#29FF06>ᴄᴏɴꜰɪɢ ʀᴇʟᴏᴀᴅᴇᴅ!</gradient>")));
            new RecipeEditGUI(plugin).open(player);
            return;
        }

        String recipeId = gui.getRecipeIdForSlot(slot);
        if (recipeId == null) return;

        if (click == ClickType.RIGHT) {
            SoundUtil.play(player, "UI_BUTTON_CLICK", 0.7f, 1.2f);
            new RecipeSettingsGUI(plugin, recipeId).open(player);
        } else {
            boolean current = plugin.getRecipeManager().isEnabled(recipeId);
            plugin.getRecipeManager().setEnabled(recipeId, !current);
            plugin.reloadPlugin();
            SoundUtil.play(player, "UI_BUTTON_CLICK", 0.7f, 1.0f);
            new RecipeEditGUI(plugin).open(player);
        }
    }

    // ═══════════════════════════════════════
    //  RECIPE SETTINGS GUI
    // ═══════════════════════════════════════

    private void handleRecipeSettingsClick(Player player, RecipeSettingsGUI gui, int slot, ClickType click) {
        String recipeId = gui.getRecipeId();

        if (slot == RecipeSettingsGUI.BACK_SLOT) {
            SoundUtil.play(player, "UI_BUTTON_CLICK", 0.7f, 1.0f);
            new RecipeEditGUI(plugin).open(player);
            return;
        }

        if (slot == RecipeSettingsGUI.CLOSE_SLOT) {
            SoundUtil.play(player, "BLOCK_CHEST_CLOSE", 0.8f, 1.0f);
            player.closeInventory();
            return;
        }

        if (slot == RecipeSettingsGUI.TOGGLE_SLOT) {
            boolean current = plugin.getRecipeManager().isEnabled(recipeId);
            plugin.getRecipeManager().setEnabled(recipeId, !current);
            plugin.reloadPlugin();
            SoundUtil.play(player, "UI_BUTTON_CLICK", 0.7f, 1.0f);
            new RecipeSettingsGUI(plugin, recipeId).open(player);
            return;
        }

        if (slot == RecipeSettingsGUI.EDIT_GRID_SLOT) {
            SoundUtil.play(player, "UI_BUTTON_CLICK", 0.7f, 1.2f);
            new RecipeGridEditGUI(plugin, recipeId).open(player);
            return;
        }

        // Amount controls
        if (slot == RecipeSettingsGUI.DECREASE_SLOT || slot == RecipeSettingsGUI.INCREASE_SLOT) {
            String amountKey = null;
            int def = 32;
            if (recipeId.equals("string_dupe")) amountKey = "output-amount";
            else if (recipeId.equals("cobweb")) { amountKey = "string-cost"; }

            if (amountKey == null) return;

            int current = plugin.getRecipeManager().getAmount(recipeId, amountKey, def);
            int delta = (click == ClickType.RIGHT) ? 8 : 1;
            if (slot == RecipeSettingsGUI.DECREASE_SLOT) delta = -delta;

            int newVal = Math.max(1, Math.min(64, current + delta));
            plugin.getRecipeManager().setAmount(recipeId, amountKey, newVal);
            plugin.reloadPlugin();
            SoundUtil.play(player, "UI_BUTTON_CLICK", 0.7f, 1.2f);
            new RecipeSettingsGUI(plugin, recipeId).open(player);
        }
    }

    // ═══════════════════════════════════════
    //  RECIPE GRID EDIT GUI
    // ═══════════════════════════════════════

    private void handleRecipeGridEditClick(Player player, RecipeGridEditGUI gui, int slot, ClickType click) {
        String recipeId = gui.getRecipeId();
        Material[] grid = gui.getWorkingGrid();

        if (slot == RecipeGridEditGUI.BACK_SLOT) {
            SoundUtil.play(player, "UI_BUTTON_CLICK", 0.7f, 1.0f);
            new RecipeSettingsGUI(plugin, recipeId).open(player);
            return;
        }

        if (slot == RecipeGridEditGUI.CLOSE_SLOT) {
            SoundUtil.play(player, "BLOCK_CHEST_CLOSE", 0.8f, 1.0f);
            player.closeInventory();
            return;
        }

        if (slot == RecipeGridEditGUI.SAVE_SLOT) {
            plugin.getRecipeManager().saveGridToConfig(recipeId, grid);
            plugin.reloadPlugin();
            SoundUtil.play(player, "ENTITY_PLAYER_LEVELUP", 0.8f, 1.0f);
            player.sendMessage(MessageUtil.prefixed("<green>ʀᴇᴄɪᴘᴇ ɢʀɪᴅ ꜱᴀᴠᴇᴅ!</green>"));
            new RecipeGridEditGUI(plugin, recipeId, grid).open(player);
            return;
        }

        int gridIndex = gui.getGridIndex(slot);
        if (gridIndex == -1) return;

        if (click == ClickType.RIGHT) {
            // Remove ingredient
            grid[gridIndex] = null;
            SoundUtil.play(player, "UI_BUTTON_CLICK", 0.7f, 0.8f);
        } else {
            // Set ingredient from hand
            ItemStack hand = player.getInventory().getItemInMainHand();
            if (hand.getType().isAir() || !hand.getType().isItem()) {
                player.sendMessage(MessageUtil.prefixed("<red>ʜᴏʟᴅ ᴀɴ ɪᴛᴇᴍ ɪɴ ʏᴏᴜʀ ʜᴀɴᴅ!</red>"));
                return;
            }
            grid[gridIndex] = hand.getType();
            SoundUtil.play(player, "UI_BUTTON_CLICK", 0.7f, 1.2f);
        }

        // Refresh GUI with updated grid
        new RecipeGridEditGUI(plugin, recipeId, grid).open(player);
    }


}