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

import java.util.Map;

public final class RecipeEditGUI implements InventoryHolder {

    private static final int SIZE = 45;
    private final Inventory inventory;
    private final SMPUtils plugin;

    public static final int CLOSE_SLOT = 44;
    public static final int SAVE_SLOT = 40;

    public RecipeEditGUI(SMPUtils plugin) {
        this.plugin = plugin;
        String title = "<!italic><b><gradient:#FF0000:#FF6B35>ʀᴇᴄɪᴘᴇ ᴇᴅɪᴛᴏʀ</gradient></b>";
        this.inventory = Bukkit.createInventory(this, SIZE, MessageUtil.parse(title));
        setupItems();
    }

    private void setupItems() {
        ItemStack darkPane = new ItemBuilder(Material.BLACK_STAINED_GLASS_PANE)
                .name("<!italic> ")
                .build();
        ItemStack redPane = new ItemBuilder(Material.RED_STAINED_GLASS_PANE)
                .name("<!italic> ")
                .build();

        for (int i = 0; i < SIZE; i++) {
            inventory.setItem(i, darkPane);
        }

        for (int i = 0; i <= 8; i++) {
            inventory.setItem(i, redPane);
        }
        for (int i = 36; i <= 44; i++) {
            inventory.setItem(i, redPane);
        }

        ItemStack headerItem = new ItemBuilder(Material.WRITABLE_BOOK)
                .name("<!italic><b><gradient:#FF0000:#FF6B35>ʀᴇᴄɪᴘᴇ ᴇᴅɪᴛᴏʀ</gradient></b>")
                .lore(
                        "",
                        "<!italic><gray>ᴄʟɪᴄᴋ ɪᴛᴇᴍꜱ ᴛᴏ ᴛᴏɢɢʟᴇ ᴏɴ/ᴏꜰꜰ</gray>",
                        "<!italic><gray>ʀɪɢʜᴛ-ᴄʟɪᴄᴋ ᴛᴏ ᴇᴅɪᴛ ꜱᴇᴛᴛɪɴɢꜱ</gray>",
                        ""
                )
                .glow()
                .build();
        inventory.setItem(4, headerItem);

        Map<String, RecipeManager.RecipeData> recipes = plugin.getRecipeManager().getRecipes();
        int[] recipeSlots = {20, 21, 22, 23, 24};
        int index = 0;

        for (Map.Entry<String, RecipeManager.RecipeData> entry : recipes.entrySet()) {
            if (index >= recipeSlots.length) {
                break;
            }

            String recipeId = entry.getKey();
            RecipeManager.RecipeData data = entry.getValue();
            boolean enabled = plugin.getRecipeManager().isEnabled(recipeId);

            ItemBuilder builder = new ItemBuilder(data.resultMaterial())
                    .name(data.displayName());

            if (enabled) {
                builder.lore(
                        "",
                        "<!italic><green>✔ ᴇɴᴀʙʟᴇᴅ</green>",
                        "",
                        "<!italic><gray>ʟᴇꜰᴛ-ᴄʟɪᴄᴋ: ᴛᴏɢɢʟᴇ ᴏꜰꜰ</gray>",
                        "<!italic><gray>ʀɪɢʜᴛ-ᴄʟɪᴄᴋ: ᴇᴅɪᴛ ꜱᴇᴛᴛɪɴɢꜱ</gray>",
                        ""
                ).glow();
            } else {
                builder.lore(
                        "",
                        "<!italic><red>✘ ᴅɪꜱᴀʙʟᴇᴅ</red>",
                        "",
                        "<!italic><gray>ʟᴇꜰᴛ-ᴄʟɪᴄᴋ: ᴛᴏɢɢʟᴇ ᴏɴ</gray>",
                        "<!italic><gray>ʀɪɢʜᴛ-ᴄʟɪᴄᴋ: ᴇᴅɪᴛ ꜱᴇᴛᴛɪɴɢꜱ</gray>",
                        ""
                );
            }

            inventory.setItem(recipeSlots[index], builder.build());
            index++;
        }

        ItemStack saveButton = new ItemBuilder(Material.EMERALD)
                .name("<!italic><b><green>✔ ꜱᴀᴠᴇ & ʀᴇʟᴏᴀᴅ</green></b>")
                .lore(
                        "",
                        "<!italic><gray>ꜱᴀᴠᴇ ᴄʜᴀɴɢᴇꜱ ᴀɴᴅ ʀᴇʟᴏᴀᴅ</gray>",
                        ""
                )
                .glow()
                .build();
        inventory.setItem(SAVE_SLOT, saveButton);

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
        SoundUtil.play(player, "BLOCK_CHEST_OPEN", 0.8f, 1.0f);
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
}
