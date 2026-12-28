package fr.traqueur.morebees.hooks;

import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.Logger;
import fr.traqueur.morebees.api.hooks.ItemProviderHook;
import fr.traqueur.morebees.recipes.RecipeFiles;
import io.th0rgal.oraxen.api.OraxenBlocks;
import io.th0rgal.oraxen.api.OraxenItems;
import io.th0rgal.oraxen.api.events.OraxenItemsLoadedEvent;
import io.th0rgal.oraxen.items.ItemBuilder;
import io.th0rgal.oraxen.mechanics.provided.gameplay.block.BlockMechanic;
import io.th0rgal.oraxen.mechanics.provided.gameplay.noteblock.NoteBlockMechanic;
import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

public class OraxenHook implements ItemProviderHook {
    @Override
    public @Nullable String getItemName(ItemStack item) {
        return OraxenItems.getIdByItem(item);
    }

    @Override
    public @Nullable String getBlockName(Block block) {
        BlockMechanic blockMechanic = OraxenBlocks.getBlockMechanic(block);
        if (blockMechanic != null) {
            return blockMechanic.getItemID();
        }
        NoteBlockMechanic noteBlockMechanic = OraxenBlocks.getNoteBlockMechanic(block);
        if (noteBlockMechanic != null) {
            return noteBlockMechanic.getItemID();
        }
        return null;
    }

    @Override
    public ItemStack getItemFromId(String product) {
        ItemBuilder builder = OraxenItems.getItemById(product);
        if (builder == null) {
            return null;
        }
        return builder.build();
    }

    @Override
    public void onEnable(BeePlugin plugin) {
        plugin.registerListener(new ItemsListener(plugin));
        Logger.success("Oraxen hook enabled successfully!");
    }

    private record ItemsListener(BeePlugin plugin) implements Listener {

        // Recipes using these items could not be built if the items were loaded after our startup.
        @EventHandler
        public void onItemsLoaded(OraxenItemsLoadedEvent event) {
            Bukkit.getScheduler().runTask(this.plugin, () -> RecipeFiles.reload(this.plugin));
        }
    }
}
