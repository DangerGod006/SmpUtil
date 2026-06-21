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

public final class RecipeGridEditGUI implements InventoryHolder {

    private static final int SIZE = 54;

    // 3x3 grid mapped to inventory slots (left side of GUI)
    // Row0: 10 11 12
    // Row1: 19 20 21
    // Row2: 28 29 30
    public static final int[] GRID_SLOTS = {10, 11, 12, 19, 20, 21, 28, 29, 30};

    public static final int RESULT_SLOT = 24;
    public static final int SAVE_SLOT   = 43;
    public static final int BACK_SLOT   = 45;
    public static final int CLOSE_SLOT  = 53;

    private final Inventory inventory;
    private final SMPUtils plugin;
    private final String recipeId;
    // Working copy of the grid — mutable
    private final Material[] workingGrid;

    public RecipeGridEditGUI(SMPUtils plugin, String recipeId) {
        this.plugin = plugin;
        this.recipeId = recipeId;

        RecipeManager.RecipeData data = plugin.getRecipeManager().getRecipe(recipeId);
        this.workingGrid = data != null ? data.grid().clone() : new Material[9];

        String title = "<!italic><b><gradient:#FF6B35:#FFD700>ɢʀɪᴅ ᴇᴅɪᴛ: " + getPlainName(recipeId) + "</gradient></b>";
        this.inventory = Bukkit.createInventory(this, SIZE, MessageUtil.parse(title));

        setupItems(data);
    }

    // Used when refreshing with an updated grid
    public RecipeGridEditGUI(SMPUtils plugin, String recipeId, Material[] currentGrid) {
        this.plugin = plugin;
        this.recipeId = recipeId;
        this.workingGrid = currentGrid.clone();

        RecipeManager.RecipeData data = plugin.getRecipeManager().getRecipe(recipeId);

        String title = "<!italic><b><gradient:#FF6B35:#FFD700>ɢʀɪᴅ ᴇᴅɪᴛ: " + getPlainName(recipeId) + "</gradient></b>";
        this.inventory = Bukkit.createInventory(this, SIZE, MessageUtil.parse(title));

        setupItems(data);
    }

    private void setupItems(RecipeManager.RecipeData data) {
        ItemStack darkPane = new ItemBuilder(Material.BLACK_STAINED_GLASS_PANE).name("<!italic> ").build();
        ItemStack orangePane = new ItemBuilder(Material.ORANGE_STAINED_GLASS_PANE).name("<!italic> ").build();
        ItemStack grayPane = new ItemBuilder(Material.GRAY_STAINED_GLASS_PANE).name("<!italic> ").build();

        for (int i = 0; i < SIZE; i++) { inventory.setItem(i, darkPane); }

        // Top border
        for (int i = 0; i <= 8; i++) { inventory.setItem(i, orangePane); }
        // Bottom border
        for (int i = 45; i <= 53; i++) { inventory.setItem(i, orangePane); }

        // Gray border around 3x3 grid
        for (int s : new int[]{9, 18, 27, 13, 22, 31}) { inventory.setItem(s, grayPane); }

        // Header
        inventory.setItem(4, new ItemBuilder(data != null ? data.resultMaterial() : Material.CRAFTING_TABLE)
                .name("<!italic><b><gradient:#FF6B35:#FFD700>ɢʀɪᴅ ᴇᴅɪᴛᴏʀ</gradient></b>")
                .lore(
                        "",
                        "<!italic><gray>ʟᴇꜰᴛ-ᴄʟɪᴄᴋ ꜱʟᴏᴛ: ꜱᴇᴛ ɪᴛᴇᴍ ꜰʀᴏᴍ ʜᴀɴᴅ</gray>",
                        "<!italic><gray>ʀɪɢʜᴛ-ᴄʟɪᴄᴋ ꜱʟᴏᴛ: ʀᴇᴍᴏᴠᴇ ɪᴛᴇᴍ</gray>",
                        ""
                )
                .glow()
                .build());

        // Fill 3x3 grid slots
        for (int i = 0; i < 9; i++) {
            int slot = GRID_SLOTS[i];
            if (workingGrid[i] != null) {
                inventory.setItem(slot, new ItemBuilder(workingGrid[i])
                        .name("<!italic><white>" + formatName(workingGrid[i]) + "</white>")
                        .lore("", "<!italic><gray>ʀɪɢʜᴛ-ᴄʟɪᴄᴋ ᴛᴏ ʀᴇᴍᴏᴠᴇ</gray>", "")
                        .build());
            } else {
                inventory.setItem(slot, new ItemBuilder(Material.LIGHT_GRAY_STAINED_GLASS_PANE)
                        .name("<!italic><dark_gray>[ ᴇᴍᴘᴛʏ ]</dark_gray>")
                        .lore("", "<!italic><gray>ʟᴇꜰᴛ-ᴄʟɪᴄᴋ ᴡɪᴛʜ ɪᴛᴇᴍ ɪɴ ʜᴀɴᴅ ᴛᴏ ꜱᴇᴛ</gray>", "")
                        .build());
            }
        }

        // Arrow
        inventory.setItem(23, new ItemBuilder(Material.LIME_STAINED_GLASS_PANE)
                .name("<!italic><green>→</green>")
                .build());

        // Result preview
        if (data != null) {
            inventory.setItem(RESULT_SLOT, new ItemBuilder(data.resultMaterial())
                    .name(data.displayName())
                    .lore("", "<!italic><green>ʀᴇꜱᴜʟᴛ</green>", "")
                    .glow()
                    .build());
        }

        // Info panel (right side)
        inventory.setItem(33, new ItemBuilder(Material.PAPER)
                .name("<!italic><b><white>ʜᴏᴡ ᴛᴏ ᴇᴅɪᴛ</white></b>")
                .lore(
                        "",
                        "<!italic><yellow>ʟᴇꜰᴛ-ᴄʟɪᴄᴋ</yellow> <gray>ᴀ ꜱʟᴏᴛ:</gray>",
                        "<!italic><gray>ꜱᴇᴛ ɪᴛᴇᴍ ꜰʀᴏᴍ ʏᴏᴜʀ ʜᴀɴᴅ</gray>",
                        "",
                        "<!italic><red>ʀɪɢʜᴛ-ᴄʟɪᴄᴋ</red> <gray>ᴀ ꜱʟᴏᴛ:</gray>",
                        "<!italic><gray>ʀᴇᴍᴏᴠᴇ ɪɴɢʀᴇᴅɪᴇɴᴛ</gray>",
                        "",
                        "<!italic><green>ꜱᴀᴠᴇ</green> <gray>ᴛᴏ ᴀᴘᴘʟʏ ᴄʜᴀɴɢᴇꜱ</gray>",
                        ""
                )
                .build());

        // Save button
        inventory.setItem(SAVE_SLOT, new ItemBuilder(Material.EMERALD)
                .name("<!italic><b><green>✔ ꜱᴀᴠᴇ ɢʀɪᴅ</green></b>")
                .lore("", "<!italic><gray>ꜱᴀᴠᴇ & ʀᴇʟᴏᴀᴅ ʀᴇᴄɪᴘᴇ</gray>", "")
                .glow()
                .build());

        // Back button
        inventory.setItem(BACK_SLOT, new ItemBuilder(Material.SPECTRAL_ARROW)
                .name("<!italic><b><gradient:#58FF00:#29FF06>← ʙᴀᴄᴋ</gradient></b>")
                .lore("", "<!italic><gray>ʙᴀᴄᴋ ᴛᴏ ꜱᴇᴛᴛɪɴɢꜱ</gray>", "")
                .build());

        // Close button
        inventory.setItem(CLOSE_SLOT, new ItemBuilder(Material.REDSTONE)
                .name("<!italic><b><color:#FF4444>✘ ᴄʟᴏꜱᴇ</color></b>")
                .lore("", "<!italic><gray>ᴄʟɪᴄᴋ ᴛᴏ ᴄʟᴏꜱᴇ</gray>", "")
                .build());
    }

    private String formatName(Material m) {
        String name = m.name().toLowerCase().replace('_', ' ');
        StringBuilder sb = new StringBuilder();
        for (String word : name.split(" ")) {
            if (!sb.isEmpty()) {
                sb.append(" ");
            }
            sb.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return sb.toString();
    }

    private String getPlainName(String id) {
        return switch (id) {
            case "trident"      -> "ᴛʀɪᴅᴇɴᴛ";
            case "cobweb"       -> "ᴄᴏʙᴡᴇʙ";
            case "shulker_box"  -> "ꜱʜᴜʟᴋᴇʀ ʙᴏx";
            case "golden_apple" -> "ɢᴏʟᴅᴇɴ ᴀᴘᴘʟᴇ";
            case "string_dupe"  -> "ꜱᴛʀɪɴɢ ᴅᴜᴘᴇ";
            default             -> id;
        };
    }

    public void open(Player player) {
        player.openInventory(inventory);
        SoundUtil.play(player, "BLOCK_CHEST_OPEN", 0.8f, 1.0f);
    }

    public String getRecipeId() { return recipeId; }

    public Material[] getWorkingGrid() { return workingGrid; }

    public int getGridIndex(int slot) {
        for (int i = 0; i < GRID_SLOTS.length; i++) {
            if (GRID_SLOTS[i] == slot) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public @NotNull Inventory getInventory() { return inventory; }
}
