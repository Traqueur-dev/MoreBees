package fr.traqueur.morebees.hooks;

import dev.lone.itemsadder.api.CustomBlock;
import dev.lone.itemsadder.api.CustomStack;
import dev.lone.itemsadder.api.Events.ItemsAdderLoadDataEvent;
import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.Logger;
import fr.traqueur.morebees.api.hooks.ItemProviderHook;
import fr.traqueur.morebees.recipes.RecipeFiles;
import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

public class ItemsAdderHook implements ItemProviderHook {
    @Override
    public @Nullable String getItemName(ItemStack item) {
        CustomStack stack = CustomStack.byItemStack(item);
        if(stack == null) {
            return null;
        }
        return stack.getNamespacedID();
    }

    @Override
    public @Nullable String getBlockName(Block block) {
        CustomBlock customBlock = CustomBlock.byAlreadyPlaced(block);
        if(customBlock != null) {
            return customBlock.getNamespacedID();
        }
        return null;
    }

    @Override
    public ItemStack getItemFromId(String product) {
        CustomStack stack = CustomStack.getInstance(product);
        if(stack == null) {
            return null;
        }
        return stack.getItemStack();
    }

    @Override
    public void onEnable(BeePlugin plugin) {
        plugin.registerListener(new ItemsListener(plugin));
        Logger.success("ItemsAdder hook enabled successfully!");
    }

    private record ItemsListener(BeePlugin plugin) implements Listener {

        // Recipes using these items could not be built if the items were loaded after our startup.
        @EventHandler
        public void onItemsLoaded(ItemsAdderLoadDataEvent event) {
            Bukkit.getScheduler().runTask(this.plugin, () -> RecipeFiles.reload(this.plugin));
        }
    }
}
