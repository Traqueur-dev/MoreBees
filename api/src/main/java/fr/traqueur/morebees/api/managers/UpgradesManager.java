package fr.traqueur.morebees.api.managers;

import fr.traqueur.morebees.api.Manager;
import fr.traqueur.morebees.api.models.Upgrade;
import org.bukkit.Chunk;
import org.bukkit.block.Beehive;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;

import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Manages upgrades for beehives.
 * Provides methods to retrieve upgrades from items, create displays for upgrades,
 * and load beehive states with associated entities.
 */
public interface UpgradesManager extends Manager {

    /**
     * Retrieves an upgrade from the given item stack.
     *
     * @param itemStack the item stack to check for an upgrade
     * @return an Optional containing the Upgrade if found, otherwise empty
     */
    Optional<Upgrade> getUpgradeFromItem(ItemStack itemStack);

    /**
     * Creates an ItemDisplay for the given upgrade on the specified beehive block.
     *
     * @param beehiveBlock the block representing the beehive
     * @param upgrade      the upgrade to display
     * @return an ItemDisplay representing the upgrade, or null if there is no upgrade or if it is unknown
     */
    ItemDisplay createUpgradeDisplay(Block beehiveBlock, Upgrade upgrade);

    /**
     * Removes the upgrade display associated with the given UUID.
     *
     * @param displayUUID the UUID of the ItemDisplay to remove
     */
    void removeUpgradeDisplay(UUID displayUUID);

    /**
     * Makes sure a beehive with an upgrade has exactly one icon, facing the same way as the hive and following the
     * current settings, and removes the extra ones. Does nothing while the entities of the chunk where the icon sits are not loaded.
     * The icon of an unknown upgrade is left as it is.
     *
     * @param beehiveState the Beehive state to load
     * @param entities     the entities around the beehive, the icon can be in the next chunk
     */
    void loadBeehive(Beehive beehiveState, Stream<Entity> entities);

    /**
     * Loads every beehive concerned by the entities of a chunk: the ones it contains, and the ones of the loaded
     * neighbour chunks whose icon is in it. No chunk is loaded by this method.
     *
     * @param chunk the chunk whose entities are loaded
     */
    void loadBeehives(Chunk chunk);

    /**
     * Loads every beehive of the loaded chunks, so that they follow the current settings.
     */
    void loadBeehives();
}
