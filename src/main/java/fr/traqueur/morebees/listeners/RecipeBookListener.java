package fr.traqueur.morebees.listeners;

import fr.traqueur.recipes.api.CustomRecipe;
import io.papermc.paper.event.player.PlayerInventorySlotChangeEvent;
import org.bukkit.NamespacedKey;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Unlocks the recipes in the recipe book as Minecraft does: a player learns a recipe with the first of its ingredients.
 */
public class RecipeBookListener implements Listener {

    private final Server server;
    private final Supplier<List<CustomRecipe>> recipes;

    public RecipeBookListener(Server server, Supplier<List<CustomRecipe>> recipes) {
        this.server = server;
        this.recipes = recipes;
    }

    /**
     * To call when recipes were added: unlocks them for the online players who already have an ingredient.
     */
    public void unlockForOnlinePlayers() {
        this.server.getOnlinePlayers().forEach(this::unlockFromInventory);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        this.unlockFromInventory(event.getPlayer());
    }

    @EventHandler
    public void onSlotChange(PlayerInventorySlotChangeEvent event) {
        ItemStack item = event.getNewItemStack();
        // Most changes are only an amount
        if (!item.isEmpty() && !item.isSimilar(event.getOldItemStack())) {
            this.unlock(event.getPlayer(), List.of(item));
        }
    }

    private void unlockFromInventory(Player player) {
        this.unlock(player, Arrays.stream(player.getInventory().getContents())
                .filter(Objects::nonNull)
                .filter(item -> !item.isEmpty())
                .toList());
    }

    private void unlock(Player player, List<ItemStack> items) {
        List<NamespacedKey> unlocked = this.recipes.get().stream()
                .filter(recipe -> !player.hasDiscoveredRecipe(recipe.key()))
                .filter(recipe -> recipe.ingredients().stream().anyMatch(ingredient -> items.stream().anyMatch(ingredient::matches)))
                .map(CustomRecipe::key)
                .toList();
        if (!unlocked.isEmpty()) {
            player.discoverRecipes(unlocked);
        }
    }
}
