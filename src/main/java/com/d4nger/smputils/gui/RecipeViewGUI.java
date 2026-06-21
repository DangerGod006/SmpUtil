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

import java.util.ArrayList;
import java.util.List;

public final class RecipeViewGUI implements InventoryHolder {

    private static final int SIZE = 45;
    private final Inventory inventory;
    private final SMPUtils plugin;
    private final String recipeId;

    public static final int BACK_SLOT  = 36;
    public static final int INFO_SLOT  = 39;
    public static final int CLOSE_SLOT = 44;
    public static final int RESULT_SLOT = 15;

    // 3x3 crafting grid mapped to inventory slots:
    // Row1: 10 11 12
    // Row2: 19 20 21
    // Row3: 28 29 30
    private static final int[] GRID_SLOTS = {
            10, 11, 12,
            19, 20, 21,
            28, 29, 30
    };

    public RecipeViewGUI(SMPUtils plugin, String recipeId) {
        this.plugin   = plugin;
        this.recipeId = recipeId;

        RecipeManager.RecipeData data = plugin.getRecipeManager().getRecipe(recipeId);
        String recipeName = data != null ? getPlainName(data.id()) : "Unknown";

        String title = "<!italic><b><gradient:#FFD700:#FFA500>ʀᴇᴄɪᴘᴇꜱ : "
                + recipeName + "</gradient></b>";

        this.inventory = Bukkit.createInventory(this, SIZE, MessageUtil.parse(title));

        if (data != null) {
            setupItems(data);
        }
    }

    private void setupItems(RecipeManager.RecipeData data) {

        // ─────────────────────────────────────────
        //  Base fill - black glass everywhere
        // ─────────────────────────────────────────
        ItemStack darkPane = new ItemBuilder(Material.BLACK_STAINED_GLASS_PANE)
                .name("<!italic> ")
                .build();
        ItemStack grayPane = new ItemBuilder(Material.GRAY_STAINED_GLASS_PANE)
                .name("<!italic> ")
                .build();
        ItemStack cyanPane = new ItemBuilder(Material.CYAN_STAINED_GLASS_PANE)
                .name("<!italic> ")
                .build();

        for (int i = 0; i < SIZE; i++) {
            inventory.setItem(i, darkPane);
        }

        // ─────────────────────────────────────────
        //  Top border row (0-8) cyan
        // ─────────────────────────────────────────
        for (int i = 0; i <= 8; i++) {
            inventory.setItem(i, cyanPane);
        }

        // ─────────────────────────────────────────
        //  Header item at slot 4
        // ─────────────────────────────────────────
        ItemStack header = new ItemBuilder(data.resultMaterial())
                .name(data.displayName())
                .lore(
                        "",
                        "<!italic><gray>ᴄʀᴀꜰᴛɪɴɢ ʀᴇᴄɪᴘᴇ</gray>",
                        ""
                )
                .glow()
                .build();
        inventory.setItem(4, header);

        // ─────────────────────────────────────────
        //  Gray border columns around 3x3 grid
        //  Left:  9,  18, 27
        //  Right: 13, 22, 31
        // ─────────────────────────────────────────
        inventory.setItem(9,  grayPane);
        inventory.setItem(18, grayPane);
        inventory.setItem(27, grayPane);
        inventory.setItem(13, grayPane);
        inventory.setItem(22, grayPane);
        inventory.setItem(31, grayPane);

        // ─────────────────────────────────────────
        //  3x3 Crafting grid slots
        // ─────────────────────────────────────────
        Material[] grid    = data.grid();
        int[]      amounts = data.amounts();

        for (int i = 0; i < 9; i++) {
            int slot = GRID_SLOTS[i];

            if (grid[i] != null && amounts[i] > 0) {
                ItemStack ingredient = new ItemBuilder(grid[i], amounts[i])
                        .name("<!italic><white>" + formatMaterialName(grid[i]) + "</white>")
                        .lore(
                                "",
                                "<!italic><gray>ᴀᴍᴏᴜɴᴛ: <white>x" + amounts[i] + "</white></gray>",
                                ""
                        )
                        .build();
                inventory.setItem(slot, ingredient);
            } else {
                // Empty crafting slot stays dark
                inventory.setItem(slot, darkPane);
            }
        }

        // ─────────────────────────────────────────
        //  Arrow separator (slot 14) - lime glass
        // ─────────────────────────────────────────
        ItemStack arrowPane = new ItemBuilder(Material.LIME_STAINED_GLASS_PANE)
                .name("<!italic><green>→</green>")
                .build();
        inventory.setItem(14, arrowPane);

        // ─────────────────────────────────────────
        //  Result item (slot 15)
        //  Shows actual output amount on item stack
        // ─────────────────────────────────────────
        // Clamp result amount to valid stack size (1-64)
        int displayAmount = Math.max(1, Math.min(64, data.resultAmount()));

        ItemStack result = new ItemBuilder(data.resultMaterial(), displayAmount)
                .name(data.displayName())
                .lore(
                        "",
                        "<!italic><green>ʀᴇꜱᴜʟᴛ: <white>x" + data.resultAmount() + "</white></green>",
                        ""
                )
                .glow()
                .build();
        inventory.setItem(RESULT_SLOT, result);

        // ─────────────────────────────────────────
        //  Bottom border row (36-44) cyan
        // ─────────────────────────────────────────
        for (int i = 36; i <= 44; i++) {
            inventory.setItem(i, cyanPane);
        }

        // ─────────────────────────────────────────
        //  Back button (slot 36)
        // ─────────────────────────────────────────
        ItemStack backButton = new ItemBuilder(Material.SPECTRAL_ARROW)
                .name("<!italic><b><gradient:#58FF00:#29FF06>← ʙᴀᴄᴋ</gradient></b>")
                .lore(
                        "",
                        "<!italic><gray>ᴄʟɪᴄᴋ ᴛᴏ ɢᴏ ʙᴀᴄᴋ</gray>",
                        ""
                )
                .build();
        inventory.setItem(BACK_SLOT, backButton);

        // ─────────────────────────────────────────
        //  Info item (slot 39)
        //  Shows extra recipe info from RecipeData
        // ─────────────────────────────────────────
        List<String> extraInfo = data.extraInfo();
        ArrayList<String> infoLore = new ArrayList<>();
        infoLore.add("");
        if (extraInfo != null && !extraInfo.isEmpty()) {
            for (String line : extraInfo) {
                infoLore.add(line);
            }
        }
        infoLore.add("");
        infoLore.add("<!italic><dark_gray>ɪᴅ: " + data.id() + "</dark_gray>");
        infoLore.add("");

        ItemStack infoItem = new ItemBuilder(Material.BOOK)
                .name("<!italic><b><gradient:#AAAAAA:#CCCCCC>ʀᴇᴄɪᴘᴇ ɪɴꜰᴏ</gradient></b>")
                .lore(infoLore)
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

    private String formatMaterialName(Material material) {
        String name = material.name().toLowerCase().replace('_', ' ');
        StringBuilder formatted = new StringBuilder();
        for (String word : name.split(" ")) {
            if (!formatted.isEmpty()) {
                formatted.append(" ");
            }
            formatted.append(Character.toUpperCase(word.charAt(0)))
                    .append(word.substring(1));
        }
        return formatted.toString();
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
        String sound = plugin.getConfig()
                .getString("recipes.sounds.gui-open", "BLOCK_CHEST_OPEN");
        SoundUtil.play(player, sound, 0.8f, 1.2f);
    }

    public String getRecipeId() {
        return recipeId;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}