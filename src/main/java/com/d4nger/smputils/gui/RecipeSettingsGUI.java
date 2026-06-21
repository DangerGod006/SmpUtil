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

public final class RecipeSettingsGUI implements InventoryHolder {

    private static final int SIZE = 36;
    private final Inventory inventory;
    private final SMPUtils plugin;
    private final String recipeId;

    // Row 0 (slots 0-8):  border
    // Row 1 (slots 9-17): toggle(10), decrease(12), amount(13), increase(14), edit-grid(16)
    // Row 2 (slots 18-26): (empty / future)
    // Row 3 (slots 27-35): border — back(27), close(35)
    public static final int TOGGLE_SLOT    = 10;
    public static final int DECREASE_SLOT  = 12;
    public static final int AMOUNT_SLOT    = 13;
    public static final int INCREASE_SLOT  = 14;
    public static final int EDIT_GRID_SLOT = 16;
    public static final int BACK_SLOT      = 27;
    public static final int CLOSE_SLOT     = 35;

    public RecipeSettingsGUI(SMPUtils plugin, String recipeId) {
        this.plugin = plugin;
        this.recipeId = recipeId;

        RecipeManager.RecipeData data = plugin.getRecipeManager().getRecipe(recipeId);
        String title = "<!italic><b><gradient:#FF6B35:#FFD700>ᴇᴅɪᴛ: " + getPlainName(recipeId) + "</gradient></b>";
        this.inventory = Bukkit.createInventory(this, SIZE, MessageUtil.parse(title));

        if (data != null) {
            setupItems(data);
        }
    }

    private void setupItems(RecipeManager.RecipeData data) {
        ItemStack darkPane = new ItemBuilder(Material.BLACK_STAINED_GLASS_PANE).name("<!italic> ").build();
        ItemStack orangePane = new ItemBuilder(Material.ORANGE_STAINED_GLASS_PANE).name("<!italic> ").build();

        for (int i = 0; i < SIZE; i++) {
            inventory.setItem(i, darkPane);
        }
        for (int i = 0; i <= 8; i++) {
            inventory.setItem(i, orangePane);
        }
        for (int i = 27; i <= 35; i++) {
            inventory.setItem(i, orangePane);
        }

        // Header — result item
        inventory.setItem(4, new ItemBuilder(data.resultMaterial())
                .name(data.displayName())
                .glow()
                .build());

        boolean enabled = plugin.getRecipeManager().isEnabled(recipeId);

        // Toggle on/off
        inventory.setItem(TOGGLE_SLOT, new ItemBuilder(enabled ? Material.LIME_DYE : Material.GRAY_DYE)
                .name(enabled
                        ? "<!italic><b><green>✔ ᴇɴᴀʙʟᴇᴅ</green></b>"
                        : "<!italic><b><red>✘ ᴅɪꜱᴀʙʟᴇᴅ</red></b>")
                .lore("", "<!italic><gray>ᴄʟɪᴄᴋ ᴛᴏ ᴛᴏɢɢʟᴇ</gray>", "")
                .build());

        // Amount controls — only for string-dupe and cobweb
        if (recipeId.equals("string_dupe")) {
            int amount = plugin.getRecipeManager().getAmount("string_dupe", "output-amount", 32);
            addAmountControls(amount, "ᴏᴜᴛᴘᴜᴛ ᴀᴍᴏᴜɴᴛ");
        } else if (recipeId.equals("cobweb")) {
            int amount = plugin.getRecipeManager().getAmount("cobweb", "string-cost", 32);
            addAmountControls(amount, "ꜱᴛʀɪɴɢ ᴄᴏꜱᴛ");
        }

        // Edit Grid button
        inventory.setItem(EDIT_GRID_SLOT, new ItemBuilder(Material.CRAFTING_TABLE)
                .name("<!italic><b><gradient:#FF6B35:#FFD700>✎ ᴇᴅɪᴛ ɢʀɪᴅ</gradient></b>")
                .lore(
                        "",
                        "<!italic><gray>ᴀᴅᴅ / ʀᴇᴍᴏᴠᴇ ɪɴɢʀᴇᴅɪᴇɴᴛꜱ</gray>",
                        "<!italic><gray>ɪɴ ᴛʜᴇ ᴄʀᴀꜰᴛɪɴɢ ɢʀɪᴅ</gray>",
                        ""
                )
                .glow()
                .build());

        // Back button
        inventory.setItem(BACK_SLOT, new ItemBuilder(Material.SPECTRAL_ARROW)
                .name("<!italic><b><gradient:#58FF00:#29FF06>← ʙᴀᴄᴋ</gradient></b>")
                .lore("", "<!italic><gray>ʙᴀᴄᴋ ᴛᴏ ᴇᴅɪᴛᴏʀ</gray>", "")
                .build());

        // Close button
        inventory.setItem(CLOSE_SLOT, new ItemBuilder(Material.REDSTONE)
                .name("<!italic><b><color:#FF4444>✘ ᴄʟᴏꜱᴇ</color></b>")
                .lore("", "<!italic><gray>ᴄʟɪᴄᴋ ᴛᴏ ᴄʟᴏꜱᴇ</gray>", "")
                .build());
    }

    private void addAmountControls(int currentAmount, String label) {
        inventory.setItem(DECREASE_SLOT, new ItemBuilder(Material.RED_DYE)
                .name("<!italic><b><red>- ᴅᴇᴄʀᴇᴀꜱᴇ</red></b>")
                .lore("", "<!italic><gray>ʟᴇꜰᴛ-ᴄʟɪᴄᴋ: -1</gray>", "<!italic><gray>ʀɪɢʜᴛ-ᴄʟɪᴄᴋ: -8</gray>", "")
                .build());

        inventory.setItem(AMOUNT_SLOT, new ItemBuilder(Material.PAPER)
                .name("<!italic><b><white>" + label + ": <yellow>" + currentAmount + "</yellow></white></b>")
                .lore("", "<!italic><gray>ᴄᴜʀʀᴇɴᴛ: <white>" + currentAmount + "</white></gray>", "")
                .build());

        inventory.setItem(INCREASE_SLOT, new ItemBuilder(Material.LIME_DYE)
                .name("<!italic><b><green>+ ɪɴᴄʀᴇᴀꜱᴇ</green></b>")
                .lore("", "<!italic><gray>ʟᴇꜰᴛ-ᴄʟɪᴄᴋ: +1</gray>", "<!italic><gray>ʀɪɢʜᴛ-ᴄʟɪᴄᴋ: +8</gray>", "")
                .build());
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
        SoundUtil.play(player, "UI_BUTTON_CLICK", 0.7f, 1.2f);
    }

    public String getRecipeId() { return recipeId; }

    @Override
    public @NotNull Inventory getInventory() { return inventory; }
}
