package fr.traqueur.morebees.api.serialization;

import fr.traqueur.morebees.api.BeePlugin;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Locale;
import java.util.Optional;

/**
 * Enum representing the keys used for persistent data storage in the More Bees plugin.
 * Each key corresponds to a specific piece of data that can be stored in a {@link PersistentDataContainer}.
 */
public enum Keys {

    /** The type of a bee, an egg, a honeycomb or a honey block. */
    BEE_TYPE,
    /** The name the plugin gave to a bee, to tell it from a name given by a player. */
    BEE_NAME,
    /** Set on a bee that is invisible because of its 3D model. */
    BEE_HIDDEN_BY_MODEL,
    /** The model of BetterModel given to a bee. */
    BEE_MODEL,

    /** The upgrade and the honeycombs of a hive, on the block or on its item. */
    BEEHIVE,

    /** Inside {@link #BEEHIVE}: the honeycombs of each type. */
    INTERNAL_BEEHIVE_BEE_TYPES,
    /** Inside {@link #BEEHIVE}: the upgrade. */
    INTERNAL_BEEHIVE_UPGRADE,
    /** Inside {@link #BEEHIVE}: the entity that shows the upgrade. */
    INTERNAL_BEEHIVE_DISPLAY_ID,

    /** The kind of a tool. */
    TOOL_ID,
    /** The bees inside a tool. */
    BEES,

    /** Inside {@link #BEES}: the type of the bee. */
    INTERNAL_BEE_DATA_BEE_TYPE,
    /** Inside {@link #BEES}: whether the bee has nectar. */
    INTERNAL_BEE_DATA_HAS_NECTAR,
    /** Inside {@link #BEES}: whether the bee is an adult. */
    INTERNAL_BEE_DATA_IS_ADULT,
    /** Inside {@link #BEES}: the name given to the bee, if it has one. */
    INTERNAL_BEE_DATA_NAME,
    /** The id of an upgrade item. */
    UPGRADE_ID;

    private static final BeePlugin PLUGIN = JavaPlugin.getPlugin(BeePlugin.class);

    /**
     * Gets the key as it is written in the persistent data.
     *
     * @return the namespaced key
     */
    public NamespacedKey key() {
        return new NamespacedKey(PLUGIN, name().toLowerCase(Locale.ROOT));
    }

    /**
     * Removes this key and its value from the given {@link PersistentDataContainer}.
     * @param container the {@link PersistentDataContainer} to remove the value from
     */
    public void remove(PersistentDataContainer container) {
        container.remove(this.key());
    }

    /**
     * Retrieves the value associated with this key from the given {@link PersistentDataContainer}.
     * The value is retrieved using the {@link PersistentDataType} provided.
     * @param container the {@link PersistentDataContainer} from which to retrieve the value
     * @param type the {@link PersistentDataType} that defines how to interpret the stored data
     * @return an {@link Optional} containing the value if it exists, or empty if it does not
     * @param <T> the type of the value to retrieve
     */
    public <T> Optional<T> get(PersistentDataContainer container, PersistentDataType<?,T> type) {
        return Optional.ofNullable(container.get(this.key(), type));
    }

    /**
     * Retrieves the value associated with this key from the given {@link PersistentDataContainer}.
     * If the value does not exist, the provided default value is returned.
     * @param container the {@link PersistentDataContainer} from which to retrieve the value
     * @param type the {@link PersistentDataType} that defines how to interpret the stored data
     * @param def the default value to return if the key does not exist
     * @return the value associated with this key, or the default value if it does not exist
     * @param <T> the type of the value to retrieve
     */
    public <T> T get(PersistentDataContainer container, PersistentDataType<?,T> type, T def) {
        return container.getOrDefault(this.key(), type, def);
    }

    /**
     * Sets the value associated with this key in the given {@link PersistentDataContainer}.
     * The value is stored using the provided {@link PersistentDataType}.
     * @param container the {@link PersistentDataContainer} in which to store the value
     * @param type the {@link PersistentDataType} that defines how to store the data
     * @param value the value to store
     * @param <T> the type of the value to store
     */
    public <T> void set(PersistentDataContainer container, PersistentDataType<?,T> type, T value) {
        container.set(this.key(), type, value);
    }

}