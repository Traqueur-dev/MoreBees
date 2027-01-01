package fr.traqueur.morebees.api.settings;

import fr.traqueur.structura.annotations.Options;
import fr.traqueur.structura.annotations.defaults.DefaultDouble;
import fr.traqueur.structura.api.Loadable;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * What the centrifuges give. Their speed and their menu are in the files of the {@code machines} folder.
 *
 * @param combCrafting whether a honeycomb also becomes the {@code additional} item of its bee in a crafting grid
 * @param byProducts   what every honeycomb can give, in addition to the item of its bee
 * @param bees         the bees whose honeycombs are different
 */
public record CentrifugeSettings(boolean combCrafting,
                                 List<ByProduct> byProducts,
                                 @Options(optional = true) List<BeeRule> bees) implements Settings {

    /** Without {@code bees}, all the honeycombs are the same. */
    public CentrifugeSettings {
        bees = bees == null ? List.of() : bees;
    }

    /**
     * Gets what is different for a bee.
     *
     * @param type the type of the bee
     * @return its rule, or empty when it has none
     */
    public Optional<BeeRule> getRule(String type) {
        return bees.stream().filter(rule -> rule.bee().equals(type)).findFirst();
    }

    private static void checkChance(double chance) {
        // Written this way to refuse NaN too
        if (!(chance >= 0 && chance <= 1)) {
            throw new IllegalArgumentException("Chance must be between 0 and 1.");
        }
    }

    /**
     * An item that any honeycomb can give.
     *
     * @param item     the item
     * @param chance   from 0 to 1
     * @param consumes the slot of the machine that gives one item in exchange, such as {@code bottle}, or null
     */
    public record ByProduct(ItemStackWrapper item,
                            @DefaultDouble(1.0) double chance,
                            @Options(optional = true) @Nullable String consumes) implements Loadable {

        /**
         * Checks the chance.
         *
         * @throws IllegalArgumentException if the chance is not from 0 to 1
         */
        public ByProduct {
            checkChance(chance);
        }
    }

    /**
     * What is different for the honeycombs of a bee.
     *
     * @param bee        the type of the bee
     * @param chance     the chance to get its {@code additional} item, from 0 to 1
     * @param time       how many times longer it takes
     * @param byProducts what its honeycombs can give, in addition to what every honeycomb can give
     */
    public record BeeRule(String bee,
                          @DefaultDouble(1.0) double chance,
                          @DefaultDouble(1.0) double time,
                          @Options(optional = true) List<ByProduct> byProducts) implements Loadable {

        /**
         * Checks the values.
         *
         * @throws IllegalArgumentException if the chance is not from 0 to 1, or if the time is not above 0
         */
        public BeeRule {
            checkChance(chance);
            if (!Double.isFinite(time) || time <= 0) {
                throw new IllegalArgumentException("Time must be above 0.");
            }
            byProducts = byProducts == null ? List.of() : byProducts;
        }
    }
}
