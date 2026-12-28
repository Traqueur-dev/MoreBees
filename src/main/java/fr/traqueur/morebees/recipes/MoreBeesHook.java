package fr.traqueur.morebees.recipes;

import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.Logger;
import fr.traqueur.morebees.api.models.Tool;
import fr.traqueur.morebees.api.models.Upgrade;
import fr.traqueur.morebees.api.settings.UpgradeSettings;
import fr.traqueur.recipes.api.RecipesAPI;
import fr.traqueur.recipes.api.domains.Ingredient;
import fr.traqueur.recipes.api.hook.Hook;
import fr.traqueur.recipes.impl.domains.ItemRecipe;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Arrays;
import java.util.List;

public record MoreBeesHook(BeePlugin plugin) implements Hook {

    @Override
    public String getPluginName() {
        return this.plugin.getName();
    }

    @Override
    public Ingredient getIngredient(String data, Character sign) {
        // Fails here for an unknown id, while the loader can still report the recipe file.
        this.buildItem(data);
        return new ToolsIngredient(this.plugin, data, sign);
    }

    @Override
    public ItemStack getItemStack(Player player, String resultPart) {
        try {
            return this.buildItem(resultPart);
        } catch (RuntimeException e) {
            // RecipesAPI builds results outside its error handling, so throwing here would stop every other
            // recipe. removeBrokenRecipes drops the recipes holding this placeholder right after the loading.
            return new ItemStack(Material.BARRIER);
        }
    }

    /**
     * Removes the registered recipes whose MoreBees result cannot be built, and says why.
     */
    public void removeBrokenRecipes(RecipesAPI api) {
        for (ItemRecipe recipe : List.copyOf(api.getRecipes())) {
            String[] result = recipe.result().split(":", 2);
            if (result.length != 2 || !result[0].equalsIgnoreCase(this.getPluginName())) {
                continue;
            }
            try {
                this.buildItem(result[1]);
            } catch (RuntimeException e) {
                api.removeRecipe(recipe);
                Logger.severe("Recipe '{}' skipped: {}", recipe.recipeName(), e.getMessage());
            }
        }
    }

    /**
     * Builds the tool or the upgrade with the given id.
     *
     * @throws IllegalArgumentException if there is no such item or if its configuration is invalid
     */
    private ItemStack buildItem(String id) {
        return Arrays.stream(Tool.values())
                .filter(tool -> tool.name().equalsIgnoreCase(id))
                .findFirst()
                .map(tool -> tool.itemStack(List.of()))
                .or(() -> this.plugin.getSettings(UpgradeSettings.class).getUpgrade(id).map(Upgrade::build))
                .orElseThrow(() -> new IllegalArgumentException("unknown tool or upgrade id '" + id + "'"));
    }
}
