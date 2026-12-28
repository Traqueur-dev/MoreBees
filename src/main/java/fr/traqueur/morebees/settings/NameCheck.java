package fr.traqueur.morebees.settings;

import fr.traqueur.morebees.api.models.BeeType;
import fr.traqueur.morebees.api.models.Mutation;
import fr.traqueur.morebees.api.settings.BreedSettings;
import fr.traqueur.morebees.api.settings.GlobalSettings;
import fr.traqueur.structura.schema.UnknownKeys;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Looks for the names of the settings that no item or block has. Such a name is not an error for the server, but the bee
 * never finds its food, its flower or its mutation block.
 *
 * @param items  the vanilla items
 * @param blocks the vanilla blocks
 * @param custom tells whether another plugin has an item with this name
 */
public record NameCheck(Set<String> items, Set<String> blocks, Predicate<String> custom) {

    /**
     * Gets one line per wrong name, with its place in the files and the closest name when there is one.
     */
    public List<String> problems(GlobalSettings settings, BreedSettings breeds) {
        return Stream.concat(
                settings.bees().stream().flatMap(this::problems),
                breeds.mutations().stream().flatMap(this::problems)
        ).toList();
    }

    private Stream<String> problems(BeeType bee) {
        String place = "config.yml, bee '" + bee.type() + "', ";
        return Stream.concat(
                this.wrongNames(bee.foods(), this.items).map(name -> place + "foods: " + this.describe(name, "item", this.items)),
                this.wrongNames(bee.flowers(), this.blocks).map(name -> place + "flowers: " + this.describe(name, "block", this.blocks))
        );
    }

    private Stream<String> problems(Mutation mutation) {
        String place = "breeds.yml, mutation '" + mutation.parent() + "' to '" + mutation.child() + "', blocks: ";
        return this.wrongNames(mutation.blocks(), this.blocks).map(name -> place + this.describe(name, "block", this.blocks));
    }

    private Stream<String> wrongNames(List<String> names, Set<String> known) {
        return names.stream().filter(name -> !known.contains(name) && !this.custom.test(name));
    }

    private String describe(String name, String kind, Set<String> known) {
        String vanillaName = name.toUpperCase(Locale.ROOT).replace("MINECRAFT:", "");
        String suggestion = known.contains(vanillaName)
                ? vanillaName
                : UnknownKeys.closestKey(vanillaName, known).orElse(null);
        return "no " + kind + " is named '" + name + "'" + (suggestion == null ? "" : ", did you mean " + suggestion + "?");
    }
}
