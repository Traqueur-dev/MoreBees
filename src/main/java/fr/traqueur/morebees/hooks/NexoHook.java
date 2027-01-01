package fr.traqueur.morebees.hooks;

import com.nexomc.nexo.api.NexoBlocks;
import com.nexomc.nexo.api.NexoItems;
import com.nexomc.nexo.api.events.NexoItemsLoadedEvent;
import com.nexomc.nexo.items.ItemBuilder;
import com.nexomc.nexo.mechanics.custom_block.CustomBlockMechanic;
import com.nexomc.nexo.mechanics.custom_block.CustomBlockRegistry;
import com.nexomc.nexo.utils.drops.Drop;
import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.hooks.ItemProviderHook;
import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

public class NexoHook implements ItemProviderHook, LateItems {
    @Override
    public @Nullable String getItemName(ItemStack item) {
        return NexoItems.idFromItem(item);
    }

    @Override
    public @Nullable String getBlockName(Block block) {
        CustomBlockMechanic blockMechanic = CustomBlockRegistry.INSTANCE.getMechanic(block);
        if (blockMechanic != null) {
            return blockMechanic.getItemID();
        }
        return null;
    }

    @Override
    public boolean removeBlock(Block block) {
        return NexoBlocks.remove(block.getLocation(), null, Drop.emptyDrop());
    }

    @Override
    public ItemStack getItemFromId(String product) {
        ItemBuilder builder = NexoItems.itemFromId(product);
        if (builder == null) {
            return null;
        }
        return builder.build();
    }

    @Override
    public boolean areItemsLoaded() {
        return !NexoItems.itemNames().isEmpty();
    }

    @Override
    public void onEnable(BeePlugin plugin) {
        plugin.registerListener(new ItemsListener(plugin));
        plugin.getSLF4JLogger().info("Nexo hook enabled successfully!");
    }

    private record ItemsListener(BeePlugin plugin) implements Listener {

        // Recipes using these items could not be built if the items were loaded after our startup.
        @EventHandler
        public void onItemsLoaded(NexoItemsLoadedEvent event) {
            Bukkit.getScheduler().runTask(this.plugin, this.plugin::reloadRecipes);
        }
    }
}
