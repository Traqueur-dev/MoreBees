package fr.traqueur.morebees.recipes;

import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.models.Tool;
import fr.traqueur.morebees.api.models.Upgrade;
import fr.traqueur.morebees.api.settings.UpgradeSettings;
import fr.traqueur.recipes.api.domains.Ingredient;
import fr.traqueur.recipes.api.hook.Hook;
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
            // recipe. RecipeFiles removes the recipes holding this placeholder right after the loading.
            return new ItemStack(Material.BARRIER);
        }
    }

    /**
     * Builds the tool or the upgrade with the given id.
     *
     * @throws IllegalArgumentException if there is no such item or if its configuration is invalid
     */
    ItemStack buildItem(String id) {
        return Arrays.stream(Tool.values())
                .filter(tool -> tool.name().equalsIgnoreCase(id))
                .findFirst()
                .map(tool -> tool.itemStack(List.of()))
                .or(() -> this.plugin.getSettings(UpgradeSettings.class).getUpgrade(id).map(Upgrade::build))
                .orElseThrow(() -> new IllegalArgumentException("unknown tool or upgrade id '" + id + "'"));
    }
}
