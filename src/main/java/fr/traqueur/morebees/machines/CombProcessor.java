package fr.traqueur.morebees.machines;

import fr.traqueur.ingenia.api.Job;
import fr.traqueur.ingenia.api.Machine;
import fr.traqueur.ingenia.api.Processor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * The work of a centrifuge. A block counts as the four combs it is made of: as long, and as many draws.
 *
 * @param combs       what each comb gives
 * @param ticks       the duration of one comb
 * @param bonusChance the chance to get the item of the bee twice
 */
record CombProcessor(Combs combs, int ticks, double bonusChance) implements Processor {

    static final int COMBS_IN_A_BLOCK = 4;
    private static final Set<String> OPTIONS = Set.of("ticks", "bonus-chance");

    /** @throws IllegalArgumentException with what is wrong in the options of the file */
    static CombProcessor of(Combs combs, ConfigurationSection options) {
        for (String option : options.getKeys(false)) {
            if (!OPTIONS.contains(option)) {
                throw new IllegalArgumentException("options." + option + ": does not exist, the options are ticks and bonus-chance");
            }
        }
        if (!options.isInt("ticks") || options.getInt("ticks") < 1) {
            throw new IllegalArgumentException("options.ticks: must be a whole number, at least 1");
        }
        Object bonus = options.get("bonus-chance", 0);
        if (!(bonus instanceof Number number && number.doubleValue() >= 0 && number.doubleValue() <= 1)) {
            throw new IllegalArgumentException("options.bonus-chance: must be from 0 to 1");
        }
        return new CombProcessor(combs, options.getInt("ticks"), number.doubleValue());
    }

    @Override
    public boolean accepts(ItemStack item) {
        return this.combs.find(item).isPresent();
    }

    @Override
    public Optional<Job> next(ItemStack input, Machine machine) {
        return this.combs.find(input).map(comb -> {
            int draws = comb.isBlock() ? COMBS_IN_A_BLOCK : 1;
            long duration = Math.round(this.ticks * comb.content().time() * draws);
            return new Job(1, (int) Math.clamp(duration, 1, Integer.MAX_VALUE), done -> this.draw(comb.content(), draws, done));
        });
    }

    private List<ItemStack> draw(Combs.Content content, int draws, Machine machine) {
        List<ItemStack> results = new ArrayList<>();
        for (int i = 0; i < draws; i++) {
            if (happens(content.chance())) {
                results.add(content.resource().clone());
                if (happens(this.bonusChance)) {
                    results.add(content.resource().clone());
                }
            }
            for (Combs.Extra extra : this.combs.extras()) {
                if (happens(extra.chance()) && (extra.consumes() == null || take(machine, extra.consumes()))) {
                    results.add(extra.item().clone());
                }
            }
        }
        return results;
    }

    private static boolean take(Machine machine, String slot) {
        try {
            return machine.take(slot, 1);
        } catch (IllegalArgumentException e) {
            return false; // The menu of this machine has no such slot
        }
    }

    private static boolean happens(double chance) {
        return ThreadLocalRandom.current().nextDouble() < chance;
    }
}
