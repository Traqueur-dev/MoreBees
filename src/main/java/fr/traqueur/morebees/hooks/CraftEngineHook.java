package fr.traqueur.morebees.hooks;

import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.hooks.ItemProviderHook;
import net.momirealms.craftengine.bukkit.api.CraftEngineBlocks;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import net.momirealms.craftengine.bukkit.api.event.CraftEngineReloadEvent;
import net.momirealms.craftengine.bukkit.item.BukkitItemDefinition;
import net.momirealms.craftengine.core.block.ImmutableBlockState;
import net.momirealms.craftengine.core.util.Key;
import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

public class CraftEngineHook implements ItemProviderHook, LateItems {
    @Override
    public @Nullable String getItemName(ItemStack item) {
        Key id = CraftEngineItems.getCustomItemId(item);
        return id == null ? null : id.asString();
    }

    @Override
    public @Nullable String getBlockName(Block block) {
        ImmutableBlockState state = CraftEngineBlocks.getCustomBlockState(block);
        return state == null || state.isEmpty() ? null : state.owner().value().id().asString();
    }

    @Override
    public boolean removeBlock(Block block) {
        return CraftEngineBlocks.remove(block);
    }

    @Override
    public ItemStack getItemFromId(String product) {
        // Without a namespace, CraftEngine would look for the id in all of them: DIAMOND has to stay the one of Minecraft
        BukkitItemDefinition item = product.contains(":") ? CraftEngineItems.byId(Key.of(product)) : null;
        return item == null ? null : item.buildBukkitItem();
    }

    @Override
    public boolean areItemsLoaded() {
        return !CraftEngineItems.loadedItems().isEmpty();
    }

    @Override
    public void onEnable(BeePlugin plugin) {
        plugin.registerListener(new ItemsListener(plugin));
        plugin.getSLF4JLogger().info("CraftEngine hook enabled successfully!");
    }

    private record ItemsListener(BeePlugin plugin) implements Listener {

        // Recipes using these items could not be built if the items were loaded after our startup.
        @EventHandler
        public void onItemsLoaded(CraftEngineReloadEvent event) {
            Bukkit.getScheduler().runTask(this.plugin, this.plugin::reloadRecipes);
        }
    }
}
