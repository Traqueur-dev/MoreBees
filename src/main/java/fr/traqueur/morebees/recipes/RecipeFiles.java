package fr.traqueur.morebees.recipes;

import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.Logger;
import fr.traqueur.morebees.api.managers.BeeManager;
import fr.traqueur.recipes.api.RecipesAPI;
import fr.traqueur.recipes.impl.domains.ItemRecipe;

import java.util.List;

/**
 * Loads the recipes of the "recipes" folder and drops those whose result cannot be built.
 */
public final class RecipeFiles {

    private RecipeFiles() {
    }

    public static void load(BeePlugin plugin) {
        try {
            plugin.getRecipeLoader().load();
        } catch (RuntimeException e) {
            Logger.severe("Some recipe files could not be registered: {}", e.getMessage());
        }
        removeBrokenResults(plugin);
    }

    /**
     * Registers every recipe again, both from the files and from the bee types.
     */
    public static void reload(BeePlugin plugin) {
        plugin.getRecipesAPI().unregisterRecipes();
        load(plugin);
        plugin.getManager(BeeManager.class).registerRecipes();
    }

    private static void removeBrokenResults(BeePlugin plugin) {
        RecipesAPI api = plugin.getRecipesAPI();
        MoreBeesHook hook = new MoreBeesHook(plugin);
        for (ItemRecipe recipe : List.copyOf(api.getRecipes())) {
            String[] result = recipe.result().split(":", 2);
            if (result.length != 2 || !result[0].equalsIgnoreCase(hook.getPluginName())) {
                continue;
            }
            try {
                hook.buildItem(result[1]);
            } catch (RuntimeException e) {
                api.removeRecipe(recipe);
                Logger.severe("Recipe '{}' skipped: {}", recipe.recipeName(), e.getMessage());
            }
        }
    }
}
