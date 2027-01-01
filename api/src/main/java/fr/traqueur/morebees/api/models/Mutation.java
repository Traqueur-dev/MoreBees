package fr.traqueur.morebees.api.models;

import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.settings.GlobalSettings;
import fr.traqueur.morebees.api.util.Util;
import fr.traqueur.structura.annotations.Options;
import fr.traqueur.structura.annotations.defaults.DefaultDouble;
import fr.traqueur.structura.api.Loadable;
import org.bukkit.block.Block;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * What a bee with nectar can become when it flies over a block.
 *
 * @param parent     the type of the bee
 * @param child      the bee type of the egg it drops
 * @param blocks     the names of the blocks that trigger it
 * @param chance     the chance of each try, from 0 to 1. A failed try costs the nectar of the bee, and the block stays
 * @param conditions where and when this mutation exists
 */
public record Mutation(String parent,
                       String child,
                       List<String> blocks,
                       @DefaultDouble(1.0) double chance,
                       @Options(optional = true) Conditions conditions) implements Loadable {

    private static final Logger LOGGER = LoggerFactory.getLogger("MoreBees");

    /**
     * Checks the values, and warns in the console about unknown bee types and biomes.
     *
     * @throws IllegalArgumentException if the chance is not from 0 to 1
     */
    public Mutation {
        conditions = conditions == null ? Conditions.NONE : conditions;
        if (chance < 0 || chance > 1) {
            throw new IllegalArgumentException("Chance must be between 0 and 1.");
        }
        if (blocks.isEmpty()) {
            LOGGER.warn("Mutation with empty blocks: {} -> {}", parent, child);
        }
        Set<String> types = new HashSet<>();
        types.add(child);
        types.add(parent);

        if (!BeePlugin.getPlugin(BeePlugin.class).getSettings(GlobalSettings.class).contains(types.toArray(String[]::new))) {
            LOGGER.warn("Some bee types in mutation {} -> {} are not defined in settings: {}", parent, child, types);
        }

        List<String> unknownBiomes = conditions.unknownBiomes();
        if (!unknownBiomes.isEmpty()) {
            LOGGER.warn("Some biomes in mutation {} -> {} do not exist: {}", parent, child, unknownBiomes);
        }
    }

    /**
     * Tells whether a block triggers this mutation now. The chance is not used here.
     *
     * @param block the block under the bee
     * @return true if it is one of the blocks and the conditions are met
     */
    public boolean canMutate(Block block) {
        return Util.isValidBlock(block, blocks) && conditions.test(block.getLocation());
    }

}
