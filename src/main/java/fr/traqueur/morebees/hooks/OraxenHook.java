package fr.traqueur.morebees.hooks;

import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.hooks.ItemProviderHook;
import io.th0rgal.oraxen.api.OraxenBlocks;
import io.th0rgal.oraxen.api.OraxenFurniture;
import io.th0rgal.oraxen.api.OraxenItems;
import io.th0rgal.oraxen.api.events.OraxenItemsLoadedEvent;
import io.th0rgal.oraxen.items.ItemBuilder;
import io.th0rgal.oraxen.mechanics.provided.gameplay.block.BlockMechanic;
import io.th0rgal.oraxen.mechanics.provided.gameplay.furniture.FurnitureMechanic;
import io.th0rgal.oraxen.mechanics.provided.gameplay.noteblock.NoteBlockMechanic;
import io.th0rgal.oraxen.mechanics.provided.gameplay.stringblock.StringBlockMechanic;
import io.th0rgal.oraxen.utils.drops.Drop;
import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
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
        StringBlockMechanic stringBlockMechanic = OraxenBlocks.getStringMechanic(block);
        if (stringBlockMechanic != null) {
            return stringBlockMechanic.getItemID();
        }
        FurnitureMechanic furnitureMechanic = OraxenFurniture.getFurnitureMechanic(block);
        if (furnitureMechanic != null) {
            return furnitureMechanic.getItemID();
        }
        return null;
    }

    @Override
    public boolean removeBlock(Block block) {
        FurnitureMechanic furniture = OraxenFurniture.getFurnitureMechanic(block);
        if (furniture != null) {
            Entity base = furniture.getBaseEntity(block);
            // Without a player, Oraxen drops nothing: neither the furniture nor what it stores
            return base != null && !furniture.isStorage() && OraxenFurniture.remove(base, null);
        }
        if (OraxenBlocks.getBlockMechanic(block) != null) {
            // Oraxen has no method to remove these ones, they are only a block
            return ItemProviderHook.super.removeBlock(block);
        }
        return OraxenBlocks.remove(block.getLocation(), null, Drop.emptyDrop());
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
        plugin.getSLF4JLogger().info("Oraxen hook enabled successfully!");
    }

    private record ItemsListener(BeePlugin plugin) implements Listener {

        // Recipes using these items could not be built if the items were loaded after our startup.
        @EventHandler
        public void onItemsLoaded(OraxenItemsLoadedEvent event) {
            Bukkit.getScheduler().runTask(this.plugin, this.plugin::reloadRecipes);
        }
    }
}
