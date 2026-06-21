package com.d4nger.smputils.managers;

import com.d4nger.smputils.SMPUtils;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;

import java.io.File;
import java.io.IOException;
import java.util.*;

public final class RecipeManager {

    private final SMPUtils plugin;
    private final List<NamespacedKey> registeredKeys = new ArrayList<>();
    private final Map<String, RecipeData> recipes = new LinkedHashMap<>();

    private File recipesFile;
    private FileConfiguration recipesConfig;

    public RecipeManager(SMPUtils plugin) {
        this.plugin = plugin;
        loadRecipesFile();
    }

    // ─────────────────────────────────────────
    //  File I/O
    // ─────────────────────────────────────────

    private void loadRecipesFile() {
        recipesFile = new File(plugin.getDataFolder(), "recipes.yml");
        if (!recipesFile.exists()) {
            plugin.saveResource("recipes.yml", false);
        }
        recipesConfig = YamlConfiguration.loadConfiguration(recipesFile);
    }

    public void reloadRecipesFile() {
        loadRecipesFile();
    }

    public FileConfiguration getRecipesConfig() {
        return recipesConfig;
    }

    public void saveRecipesConfig() {
        try {
            recipesConfig.save(recipesFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save recipes.yml: " + e.getMessage());
        }
    }

    // ─────────────────────────────────────────
    //  Register / Unregister
    // ─────────────────────────────────────────

    public void registerAllRecipes() {
        recipes.clear();
        registerTridentRecipe();
        registerCobwebRecipe();
        registerShulkerBoxRecipe();
        registerGoldenAppleRecipe();
        registerStringDupeRecipe();
    }

    public void unregisterAllRecipes() {
        for (NamespacedKey key : registeredKeys) {
            plugin.getServer().removeRecipe(key);
        }
        registeredKeys.clear();
        recipes.clear();
    }

    // ─────────────────────────────────────────
    //  Individual recipe registrations
    // ─────────────────────────────────────────

    private void registerTridentRecipe() {
        Material[] defaults = {
                null, Material.IRON_INGOT, Material.IRON_INGOT,
                null, Material.DIAMOND,    Material.IRON_INGOT,
                null, Material.DIAMOND,    null
        };
        Material[] grid = loadGrid("trident", defaults);
        int resultAmount = recipesConfig.getInt("recipes.trident.result-amount", 1);
        if (recipesConfig.getBoolean("recipes.trident.enabled", true)) {
            NamespacedKey key = new NamespacedKey(plugin, "custom_trident");
            plugin.getServer().addRecipe(buildShapedRecipe(key, Material.TRIDENT, resultAmount, grid));
            registeredKeys.add(key);
        }
        recipes.put("trident", new RecipeData(
                "trident", Material.TRIDENT,
                "<!italic><b><gradient:#00BFFF:#1E90FF>ᴛʀɪᴅᴇɴᴛ</gradient></b>",
                grid, buildAmounts(grid), resultAmount,
                List.of("<!italic><gray>3 ɪʀᴏɴ ɪɴɢᴏᴛꜱ + 2 ᴅɪᴀᴍᴏɴᴅꜱ</gray>",
                        "<!italic><gray>ᴄʀᴀꜰᴛᴀʙʟᴇ ᴛʀɪᴅᴇɴᴛ ꜰᴏʀ ꜱᴍᴘ</gray>")));
    }

    private void registerCobwebRecipe() {
        Material[] defaults = {
                Material.STRING, Material.STRING, null,
                null,            Material.STRING, null,
                Material.STRING, Material.STRING, null
        };
        Material[] grid = loadGrid("cobweb", defaults);
        int resultAmount = recipesConfig.getInt("recipes.cobweb.result-amount", 1);
        if (recipesConfig.getBoolean("recipes.cobweb.enabled", true)) {
            NamespacedKey key = new NamespacedKey(plugin, "custom_cobweb");
            plugin.getServer().addRecipe(buildShapedRecipe(key, Material.COBWEB, resultAmount, grid));
            registeredKeys.add(key);
        }
        recipes.put("cobweb", new RecipeData(
                "cobweb", Material.COBWEB,
                "<!italic><b><gradient:#CCCCCC:#FFFFFF>ᴄᴏʙᴡᴇʙ</gradient></b>",
                grid, buildAmounts(grid), resultAmount,
                List.of("<!italic><gray>5 ꜱᴛʀɪɴɢ ɪɴ ᴄᴏʙᴡᴇʙ ᴘᴀᴛᴛᴇʀɴ</gray>",
                        "<!italic><gray>ʀᴇꜱᴜʟᴛ: 1 ᴄᴏʙᴡᴇʙ</gray>")));
    }

    private void registerShulkerBoxRecipe() {
        Material[] defaults = {
                Material.DIAMOND, Material.DIAMOND, Material.DIAMOND,
                Material.DIAMOND, Material.CHEST,   Material.DIAMOND,
                Material.DIAMOND, Material.DIAMOND, Material.DIAMOND
        };
        Material[] grid = loadGrid("shulker_box", defaults);
        int resultAmount = recipesConfig.getInt("recipes.shulker_box.result-amount", 1);
        if (recipesConfig.getBoolean("recipes.shulker_box.enabled", true)) {
            NamespacedKey key = new NamespacedKey(plugin, "custom_shulker_box");
            plugin.getServer().addRecipe(buildShapedRecipe(key, Material.SHULKER_BOX, resultAmount, grid));
            registeredKeys.add(key);
        }
        recipes.put("shulker_box", new RecipeData(
                "shulker_box", Material.SHULKER_BOX,
                "<!italic><b><gradient:#DA70D6:#9B59B6>ꜱʜᴜʟᴋᴇʀ ʙᴏx</gradient></b>",
                grid, buildAmounts(grid), resultAmount,
                List.of("<!italic><gray>8 ᴅɪᴀᴍᴏɴᴅꜱ + 1 ᴄʜᴇꜱᴛ</gray>",
                        "<!italic><gray>ᴏʙᴛᴀɪɴᴀʙʟᴇ ᴡɪᴛʜᴏᴜᴛ ᴇɴᴅ</gray>")));
    }

    private void registerGoldenAppleRecipe() {
        Material[] defaults = {
                null,                Material.GOLD_INGOT, null,
                Material.GOLD_INGOT, Material.APPLE,      Material.GOLD_INGOT,
                null,                Material.GOLD_INGOT, null
        };
        Material[] grid = loadGrid("golden_apple", defaults);
        int resultAmount = recipesConfig.getInt("recipes.golden_apple.result-amount", 1);
        if (recipesConfig.getBoolean("recipes.golden_apple.enabled", true)) {
            NamespacedKey key = new NamespacedKey(plugin, "custom_golden_apple");
            plugin.getServer().addRecipe(buildShapedRecipe(key, Material.GOLDEN_APPLE, resultAmount, grid));
            registeredKeys.add(key);
        }
        recipes.put("golden_apple", new RecipeData(
                "golden_apple", Material.GOLDEN_APPLE,
                "<!italic><b><gradient:#FFD700:#FFA500>ɢᴏʟᴅᴇɴ ᴀᴘᴘʟᴇ</gradient></b>",
                grid, buildAmounts(grid), resultAmount,
                List.of("<!italic><gray>4 ɢᴏʟᴅ ɪɴɢᴏᴛꜱ + 1 ᴀᴘᴘʟᴇ</gray>",
                        "<!italic><gray>ʙᴀʟᴀɴᴄᴇᴅ ꜱᴍᴘ ʀᴇᴄɪᴘᴇ</gray>")));
    }

    private void registerStringDupeRecipe() {
        int outputAmount = Math.max(1, Math.min(64,
                recipesConfig.getInt("recipes.string_dupe.output-amount", 32)));
        Material[] defaults = {
                null, null,            null,
                null, Material.STRING, null,
                null, null,            null
        };
        Material[] grid = loadGrid("string_dupe", defaults);
        if (recipesConfig.getBoolean("recipes.string_dupe.enabled", true)) {
            NamespacedKey key = new NamespacedKey(plugin, "custom_string_dupe");
            plugin.getServer().addRecipe(buildShapedRecipe(key, Material.STRING, outputAmount, grid));
            registeredKeys.add(key);
        }
        recipes.put("string_dupe", new RecipeData(
                "string_dupe", Material.STRING,
                "<!italic><b><gradient:#55FF55:#00AA00>ꜱᴛʀɪɴɢ ᴅᴜᴘʟɪᴄᴀᴛɪᴏɴ</gradient></b>",
                grid, buildAmounts(grid), outputAmount,
                List.of("<!italic><gray>ᴘʟᴀᴄᴇ 1 ꜱᴛʀɪɴɢ ɪɴ ᴄᴇɴᴛᴇʀ</gray>",
                        "<!italic><green>ɢᴇᴛ " + outputAmount + " ꜱᴛʀɪɴɢ ʙᴀᴄᴋ!</green>",
                        "<!italic><dark_gray>ꜱᴍᴘ ꜱᴛʀɪɴɢ ᴅᴜᴘɪɴɢ ʀᴇᴄɪᴘᴇ</dark_gray>")));
    }

    // ─────────────────────────────────────────
    //  Grid save / load
    // ─────────────────────────────────────────

    public void saveGridToConfig(String recipeId, Material[] grid) {
        String base = "recipes." + recipeId + ".grid";
        for (int i = 0; i < 9; i++) {
            recipesConfig.set(base + "." + i, grid[i] != null ? grid[i].name() : "AIR");
        }
        saveRecipesConfig();
    }

    public Material[] loadGrid(String recipeId, Material[] defaults) {
        String base = "recipes." + recipeId + ".grid";
        if (!recipesConfig.contains(base)) return defaults;
        Material[] grid = new Material[9];
        for (int i = 0; i < 9; i++) {
            String name = recipesConfig.getString(base + "." + i, "AIR");
            try {
                Material m = Material.valueOf(name);
                grid[i] = (m == Material.AIR) ? null : m;
            } catch (IllegalArgumentException e) {
                grid[i] = defaults != null ? defaults[i] : null;
            }
        }
        return grid;
    }

    // ─────────────────────────────────────────
    //  Enabled / amount setters (write to recipes.yml)
    // ─────────────────────────────────────────

    public boolean isEnabled(String recipeId) {
        return recipesConfig.getBoolean("recipes." + recipeId + ".enabled", true);
    }

    public void setEnabled(String recipeId, boolean enabled) {
        recipesConfig.set("recipes." + recipeId + ".enabled", enabled);
        saveRecipesConfig();
    }

    public int getAmount(String recipeId, String key, int def) {
        return recipesConfig.getInt("recipes." + recipeId + "." + key, def);
    }

    public void setAmount(String recipeId, String key, int value) {
        recipesConfig.set("recipes." + recipeId + "." + key, value);
        // keep result-amount in sync for string_dupe
        if (recipeId.equals("string_dupe") && key.equals("output-amount")) {
            recipesConfig.set("recipes.string_dupe.result-amount", value);
        }
        saveRecipesConfig();
    }

    // ─────────────────────────────────────────
    //  Helpers
    // ─────────────────────────────────────────

    private ShapedRecipe buildShapedRecipe(NamespacedKey key, Material result, int amount, Material[] grid) {
        ShapedRecipe recipe = new ShapedRecipe(key, new ItemStack(result, amount));
        char[] chars = {'A', 'B', 'C', 'D', 'E', 'F', 'G', 'H', 'I'};
        Map<Material, Character> matToChar = new LinkedHashMap<>();
        int idx = 0;
        for (Material m : grid) {
            if (m != null && !matToChar.containsKey(m)) {
                matToChar.put(m, chars[idx++]);
            }
        }
        StringBuilder[] rows = new StringBuilder[3];
        for (int r = 0; r < 3; r++) {
            rows[r] = new StringBuilder();
            for (int c = 0; c < 3; c++) {
                Material m = grid[r * 3 + c];
                rows[r].append(m != null ? matToChar.get(m) : ' ');
            }
        }
        recipe.shape(rows[0].toString(), rows[1].toString(), rows[2].toString());
        for (Map.Entry<Material, Character> e : matToChar.entrySet()) {
            recipe.setIngredient(e.getValue(), e.getKey());
        }
        return recipe;
    }

    private int[] buildAmounts(Material[] grid) {
        int[] amounts = new int[9];
        for (int i = 0; i < 9; i++) {
            amounts[i] = grid[i] != null ? 1 : 0;
        }
        return amounts;
    }

    public Map<String, RecipeData> getRecipes() {
        return Collections.unmodifiableMap(recipes);
    }

    public RecipeData getRecipe(String id) {
        return recipes.get(id);
    }

    public record RecipeData(
            String id,
            Material resultMaterial,
            String displayName,
            Material[] grid,
            int[] amounts,
            int resultAmount,
            List<String> extraInfo
    ) {}
}
