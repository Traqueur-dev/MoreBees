package fr.traqueur.morebees.listeners;

import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.managers.ToolsManager;
import fr.traqueur.morebees.api.managers.UpgradesManager;
import fr.traqueur.morebees.machines.BeeMachines;
import org.bukkit.Keyed;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Crafter;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.ComplexRecipe;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;

import java.util.Arrays;

/**
 * Keeps the tools, the upgrades and the machines from being used in a recipe of Minecraft as the item they are made of.
 */
public class CraftingListener implements Listener {

    private final BeePlugin plugin;
    private final BeeMachines machines;

    public CraftingListener(BeePlugin plugin, BeeMachines machines) {
        this.plugin = plugin;
        this.machines = machines;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPrepare(PrepareItemCraftEvent event) {
        if (this.isVanillaCraft(event.getRecipe(), event.getInventory().getResult())
                && this.hasOwnItem(event.getInventory().getMatrix())) {
            event.getInventory().setResult(null);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCrafter(CrafterCraftEvent event) {
        if (this.isVanillaCraft(event.getRecipe(), event.getResult())
                && event.getBlock().getState() instanceof Crafter crafter
                && this.hasOwnItem(crafter.getInventory().getContents())) {
            event.setCancelled(true);
        }
    }

    // RecipesAPI runs before: when a recipe of a file matches, it has already replaced the result of the vanilla one
    private boolean isVanillaCraft(Recipe recipe, ItemStack result) {
        return recipe instanceof Keyed keyed
                && keyed.getKey().getNamespace().equals(NamespacedKey.MINECRAFT)
                && (recipe instanceof ComplexRecipe || recipe.getResult().isSimilar(result));
    }

    private boolean hasOwnItem(ItemStack[] grid) {
        ToolsManager tools = this.plugin.getManager(ToolsManager.class);
        UpgradesManager upgrades = this.plugin.getManager(UpgradesManager.class);
        return Arrays.stream(grid).anyMatch(item -> tools.getTool(item).isPresent()
                || upgrades.getUpgradeFromItem(item).isPresent()
                || this.machines.isMachine(item));
    }
}
