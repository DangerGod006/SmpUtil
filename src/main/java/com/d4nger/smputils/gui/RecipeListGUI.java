package com.d4nger.smputils.gui;

import com.d4nger.smputils.SMPUtils;
import com.d4nger.smputils.managers.RecipeManager;
import com.d4nger.smputils.util.ItemBuilder;
import com.d4nger.smputils.util.MessageUtil;
import com.d4nger.smputils.util.SoundUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;

public final class RecipeListGUI implements InventoryHolder {

    private static final int SIZE = 45;
    private final Inventory inventory;
    private final SMPUtils plugin;

    public static final int CLOSE_SLOT = 44;
    public static final int INFO_SLOT = 40;

    public RecipeListGUI(SMPUtils plugin) {
        this.plugin = plugin;
        String title = "<!italic>" + plugin.getConfig().getString("gui.recipe-list-title",
                "<b><gradient:#FFD700:#FFA500>ᴄᴜꜱᴛᴏᴍ ʀᴇᴄɪᴘᴇꜱ</gradient></b>");
        this.inventory = Bukkit.createInventory(this, SIZE, MessageUtil.parse(title));
        setupItems();
    }

    private void setupItems() {
        // ─────────────────────────────────────────
        //  Base fill - black glass everywhere
        // ─────────────────────────────────────────
        ItemStack darkPane = new ItemBuilder(Material.BLACK_STAINED_GLASS_PANE)
                .name("<!italic> ")
                .build();
        ItemStack cyanPane = new ItemBuilder(Material.CYAN_STAINED_GLASS_PANE)
                .name("<!italic> ")
                .build();
        ItemStack yellowPane = new ItemBuilder(Material.YELLOW_STAINED_GLASS_PANE)
                .name("<!italic> ")
                .build();

        for (int i = 0; i < SIZE; i++) {
            inventory.setItem(i, darkPane);
        }

        // ─────────────────────────────────────────
        //  Top row (0-8) - cyan border
        // ─────────────────────────────────────────
        for (int i = 0; i <= 8; i++) {
            inventory.setItem(i, cyanPane);
        }

        // Yellow accent corners top
        inventory.setItem(0, yellowPane);
        inventory.setItem(8, yellowPane);

        // ─────────────────────────────────────────
        //  Bottom row (36-44) - cyan border
        // ─────────────────────────────────────────
        for (int i = 36; i <= 44; i++) {
            inventory.setItem(i, cyanPane);
        }

        // Yellow accent corners bottom
        inventory.setItem(36, yellowPane);

        // ─────────────────────────────────────────
        //  Header book (slot 4)
        // ─────────────────────────────────────────
        ItemStack headerItem = new ItemBuilder(Material.BOOK)
                .name("<!italic><b><gradient:#FFD700:#FFA500>ᴄᴜꜱᴛᴏᴍ ʀᴇᴄɪᴘᴇꜱ</gradient></b>")
                .lore(
                        "",
                        "<!italic><gray>ᴛʜᴇꜱᴇ ᴀʀᴇ ᴄᴜꜱᴛᴏᴍ ᴄʀᴀꜰᴛɪɴɢ</gray>",
                        "<!italic><gray>ʀᴇᴄɪᴘᴇꜱ ᴀᴅᴅᴇᴅ ʙʏ ᴛʜᴇ ꜱᴇʀᴠᴇʀ.</gray>",
                        "",
                        "<!italic><dark_gray>ᴄʟɪᴄᴋ ᴀɴ ɪᴛᴇᴍ ᴛᴏ ᴠɪᴇᴡ ɪᴛꜱ ʀᴇᴄɪᴘᴇ.</dark_gray>",
                        ""
                )
                .glow()
                .build();
        inventory.setItem(4, headerItem);

        // ─────────────────────────────────────────
        //  Recipe items in center (slots 20-24)
        //  [Trident] [Cobweb] [Shulker] [GApple] [StringDupe]
        // ─────────────────────────────────────────
        Map<String, RecipeManager.RecipeData> recipes = plugin.getRecipeManager().getRecipes();
        int[] recipeSlots = {20, 21, 22, 23, 24};
        int index = 0;

        for (Map.Entry<String, RecipeManager.RecipeData> entry : recipes.entrySet()) {
            if (index >= recipeSlots.length) {
                break;
            }

            RecipeManager.RecipeData data = entry.getValue();

            // Clamp display amount
            int displayAmount = Math.max(1, Math.min(64, data.resultAmount()));

            boolean enabled = plugin.getRecipeManager().isEnabled(entry.getKey());

            ItemBuilder builder;
            if (enabled) {
                builder = new ItemBuilder(data.resultMaterial(), displayAmount)
                        .name(data.displayName())
                        .lore(
                                "",
                                "<!italic><gray>ᴄʟɪᴄᴋ ᴛᴏ ᴠɪᴇᴡ ʀᴇᴄɪᴘᴇ</gray>",
                                ""
                        )
                        .glow();
            } else {
                builder = new ItemBuilder(Material.GRAY_STAINED_GLASS_PANE)
                        .name("<!italic><dark_gray>🔒 " + stripTags(data.displayName()) + "</dark_gray>")
                        .lore(
                                "",
                                "<!italic><red>✘ ᴅɪꜱᴀʙʟᴇᴅ</red>",
                                "<!italic><dark_gray>ᴛʜɪꜱ ʀᴇᴄɪᴘᴇ ɪꜱ ᴄᴜʀʀᴇɴᴛʟʏ ᴅɪꜱᴀʙʟᴇᴅ.</dark_gray>",
                                ""
                        );
            }

            // Add extra info only for enabled recipes
            if (enabled) {
                List<String> extraInfo = data.extraInfo();
                if (extraInfo != null && !extraInfo.isEmpty()) {
                    for (String info : extraInfo) {
                        if (info != null && !info.isEmpty()) {
                            builder.addLore(info);
                        }
                    }
                    builder.addLore("");
                }
            }

            inventory.setItem(recipeSlots[index], builder.build());
            index++;
        }

        // ─────────────────────────────────────────
        //  Info paper (slot 40)
        // ─────────────────────────────────────────
        ItemStack infoItem = new ItemBuilder(Material.PAPER)
                .name("<!italic><b><gradient:#AAAAAA:#CCCCCC>ɪɴꜰᴏ</gradient></b>")
                .lore(
                        "",
                        "<!italic><gray>ᴛᴏᴛᴀʟ ʀᴇᴄɪᴘᴇꜱ: <white>" + recipes.size() + "</white></gray>",
                        "<!italic><gray>ᴄʟɪᴄᴋ ᴀɴʏ ɪᴛᴇᴍ ᴀʙᴏᴠᴇ</gray>",
                        "<!italic><gray>ᴛᴏ ᴠɪᴇᴡ ɪᴛꜱ ᴄʀᴀꜰᴛɪɴɢ ʀᴇᴄɪᴘᴇ.</gray>",
                        ""
                )
                .build();
        inventory.setItem(INFO_SLOT, infoItem);

        // ─────────────────────────────────────────
        //  Close button (slot 44) - REDSTONE
        // ─────────────────────────────────────────
        ItemStack closeButton = new ItemBuilder(Material.REDSTONE)
                .name("<!italic><b><color:#FF4444>✘ ᴄʟᴏꜱᴇ</color></b>")
                .lore(
                        "",
                        "<!italic><gray>ᴄʟɪᴄᴋ ᴛᴏ ᴄʟᴏꜱᴇ</gray>",
                        ""
                )
                .build();
        inventory.setItem(CLOSE_SLOT, closeButton);
    }

    public void open(Player player) {
        player.openInventory(inventory);
        String sound = plugin.getConfig().getString("recipes.sounds.gui-open", "BLOCK_CHEST_OPEN");
        SoundUtil.play(player, sound, 0.8f, 1.0f);
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }

    public String getRecipeIdForSlot(int slot) {
        Map<String, RecipeManager.RecipeData> recipes = plugin.getRecipeManager().getRecipes();
        int[] recipeSlots = {20, 21, 22, 23, 24};
        int index = 0;
        for (String key : recipes.keySet()) {
            if (index < recipeSlots.length && recipeSlots[index] == slot) {
                return key;
            }
            index++;
        }
        return null;
    }

    public boolean isRecipeEnabled(String recipeId) {
        return plugin.getRecipeManager().isEnabled(recipeId);
    }

    private String stripTags(String miniMessage) {
        return miniMessage.replaceAll("<[^>]+>", "");
    }
}