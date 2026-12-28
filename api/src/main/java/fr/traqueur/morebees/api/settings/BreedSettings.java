package fr.traqueur.morebees.api.settings;

import fr.traqueur.morebees.api.models.BeeType;
import fr.traqueur.morebees.api.models.Breed;
import fr.traqueur.morebees.api.models.Mutation;
import org.bukkit.block.Block;

import java.util.List;
import java.util.Optional;

/**
 * Represents the settings for breeding bees, including the breeds and mutations available.
 * This class provides methods to retrieve mutations based on parent bee types and blocks.
 *
 * @param breeds    what two bees can give
 * @param mutations what a bee can become above a block
 */
public record BreedSettings(List<Breed> breeds, List<Mutation> mutations) implements Settings {

    /**
     * Retrieves the first mutation for a given parent bee type and block whose conditions are met now.
     * A bee whose type is unknown never mutates.
     *
     * @param parent the parent bee type
     * @param block  the block to check for mutation compatibility
     * @return an Optional containing the Mutation if found, otherwise empty
     */
    public Optional<Mutation> getMutation(BeeType parent, Block block) {
        if (parent.isUnknown()) {
            return Optional.empty();
        }
        return this.mutations.stream()
                .filter(mutation -> mutation.parent().equals(parent.type()) && mutation.canMutate(block))
                .findFirst();
    }

    /**
     * Tells whether a bee type has at least one mutation, whatever the block.
     *
     * @param parent the parent bee type
     * @return true if {@link #getMutation(BeeType, Block)} can find something for this type
     */
    public boolean canMutate(BeeType parent) {
        return !parent.isUnknown() && this.mutations.stream().anyMatch(mutation -> mutation.parent().equals(parent.type()));
    }
}
