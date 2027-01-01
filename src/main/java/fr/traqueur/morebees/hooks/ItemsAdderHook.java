package fr.traqueur.morebees.hooks;

import dev.lone.itemsadder.api.CustomBlock;
import dev.lone.itemsadder.api.CustomFurniture;
import dev.lone.itemsadder.api.CustomStack;
import dev.lone.itemsadder.api.Events.ItemsAdderLoadDataEvent;
import dev.lone.itemsadder.api.ItemsAdder;
import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.hooks.ItemProviderHook;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

public class ItemsAdderHook implements ItemProviderHook, LateItems {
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
        CustomFurniture furniture = this.getFurniture(block);
        return furniture == null ? null : furniture.getNamespacedID();
    }

    @Override
    public boolean removeBlock(Block block) {
        CustomFurniture furniture = this.getFurniture(block);
        if (furniture != null) {
            furniture.remove(false);
            return true;
        }
        return CustomBlock.remove(block.getLocation());
    }

    // Solid furniture stands on barriers. Looking for it on any other block would cost too much to the flower search.
    private @Nullable CustomFurniture getFurniture(Block block) {
        return block.getType() == Material.BARRIER ? CustomFurniture.byAlreadySpawned(block) : null;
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
    public boolean areItemsLoaded() {
        return ItemsAdder.areItemsLoaded();
    }

    @Override
    public void onEnable(BeePlugin plugin) {
        plugin.registerListener(new ItemsListener(plugin));
        plugin.getSLF4JLogger().info("ItemsAdder hook enabled successfully!");
    }

    private record ItemsListener(BeePlugin plugin) implements Listener {

        // Recipes using these items could not be built if the items were loaded after our startup.
        @EventHandler
        public void onItemsLoaded(ItemsAdderLoadDataEvent event) {
            Bukkit.getScheduler().runTask(this.plugin, this.plugin::reloadRecipes);
        }
    }
}
