package fr.traqueur.morebees.api.settings;

import fr.traqueur.morebees.api.models.BeeType;
import fr.traqueur.structura.annotations.Options;
import fr.traqueur.structura.annotations.defaults.DefaultBool;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Global settings for the MoreBees plugin.
 * This class holds the configuration for bees, bee tools, and other global settings.
 * <p>
 * {@link #bees()} always holds the built-in {@link BeeType#NORMAL} type: it replaces any type declared with its id.
 *
 * @param debug        whether the details are written in the log file
 * @param flyAnimation the animation of the 3D models of the bees
 * @param bees         the bee types
 * @param beeBox       the item of the bee box
 * @param beeBoxSize   how many bees a bee box takes
 * @param beeJar       the item of the bee jar
 * @param beehiveLore  the lore of the item of an upgraded hive, or null
 * @param honeyCrafting whether honeycombs and honey blocks are crafted into each other
 */
public record GlobalSettings(boolean debug,
                             String flyAnimation,
                             List<BeeType> bees,
                             ItemStackWrapper beeBox,
                             int beeBoxSize,
                             ItemStackWrapper beeJar,
                             @Options(optional = true) List<String> beehiveLore,
                             @DefaultBool(true) boolean honeyCrafting
                             ) implements Settings {

    /** Adds {@link BeeType#NORMAL} to the bee types. */
    public GlobalSettings {
        bees = new ArrayList<>(bees);
        bees.removeIf(bee -> bee.type().equals(BeeType.NORMAL.type()));
        bees.add(BeeType.NORMAL);
    }

    /**
     * Retrieves a bee type by its identifier.
     * This method searches through the list of bee types and returns the one that matches the provided
     * type identifier.
     * If no matching bee type is found, it returns an empty Optional.
     * @param type The identifier of the bee type to retrieve.
     * @return An Optional containing the BeeType if found, otherwise empty.
     */
    public Optional<BeeType> getBeeType(String type) {
        return bees.stream()
                .filter(b -> b.type().equals(type))
                .findFirst();
    }

    /**
     * Checks if the global settings contain all specified bee types.
     * This method verifies if the provided bee types are present in the global settings.
     * It returns true if all specified types are found, otherwise false.
     * The built-in {@link BeeType#NORMAL} type is always considered present.
     * @param type The bee types to check for.
     * @return True if all specified bee types are present, false otherwise.
     */
    public boolean contains(String... type) {
        for (String t : type) {
            if (!t.equals(BeeType.NORMAL.type()) && bees.stream().noneMatch(b -> b.type().equals(t))) {
                return false;
            }
        }
        return true;
    }

}
