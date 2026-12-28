package fr.traqueur.morebees.recipes;

import fr.traqueur.morebees.api.hooks.ItemProviderHook;
import fr.traqueur.recipes.api.Hook;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Gives the items of another plugin to the recipe files, as {@code <plugin>:<id>}.
 * It replaces the hook of RecipesAPI, which cannot reach the other plugins when the server downloads the library.
 */
public record ItemProviderRecipeHook(String name, ItemProviderHook provider) implements Hook {

    @Override
    public @Nullable ItemStack item(@NotNull String id, @Nullable Player player) {
        return this.provider.getItemFromId(id);
    }

    @Override
    public boolean matches(@NotNull String id, @NotNull ItemStack item) {
        return id.equals(this.provider.getItemName(item));
    }
}
