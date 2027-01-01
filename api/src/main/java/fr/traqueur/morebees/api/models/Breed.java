package fr.traqueur.morebees.api.models;

import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.settings.GlobalSettings;
import fr.traqueur.structura.annotations.Options;
import fr.traqueur.structura.api.Loadable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * What two bees can give when they breed.
 *
 * @param parents    the two bee types, in any order
 * @param child      the bee type of the child
 * @param chance     the chance to get this child, from 0 to 1. Otherwise the child has the type of one of its parents
 * @param conditions where and when this breed exists
 */
public record Breed(List<String> parents,
                    String child,
                    double chance,
                    @Options(optional = true) Conditions conditions) implements Loadable {

    private static final Logger LOGGER = LoggerFactory.getLogger("MoreBees");

    /**
     * Checks the values, and warns in the console about unknown bee types and biomes.
     *
     * @throws IllegalArgumentException if there are not two parents, no child, or if the chance is not from 0 to 1
     */
    public Breed {
        conditions = conditions == null ? Conditions.NONE : conditions;
        if (parents.size() != 2) {
            throw new IllegalArgumentException("A breed must have exactly two parents.");
        }
        if (child == null || child.isEmpty()) {
            throw new IllegalArgumentException("Child cannot be null or empty.");
        }
        if (chance < 0 || chance > 1) {
            throw new IllegalArgumentException("Chance must be between 0 and 1.");
        }

        Set<String> types = new HashSet<>(parents);
        types.add(child);

        if (!BeePlugin.getPlugin(BeePlugin.class).getSettings(GlobalSettings.class).contains(types.toArray(String[]::new))) {
            LOGGER.warn("Some bee types in breed {} are not defined in settings: {}", child, types);
        }

        List<String> unknownBiomes = conditions.unknownBiomes();
        if (!unknownBiomes.isEmpty()) {
            LOGGER.warn("Some biomes in breed {} do not exist: {}", child, unknownBiomes);
        }
    }
}
