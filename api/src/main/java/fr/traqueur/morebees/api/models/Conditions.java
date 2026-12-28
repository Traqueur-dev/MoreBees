package fr.traqueur.morebees.api.models;

import fr.traqueur.structura.annotations.Options;
import fr.traqueur.structura.api.Loadable;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Where and when a breed or a mutation can happen. A condition that is not given is always met.
 *
 * @param biomes  the ids of the biomes, for example {@code minecraft:lush_caves}. Empty for every biome
 * @param weather the weather of the world, or null for any
 * @param time    the time of the world, or null for any
 */
public record Conditions(@Options(optional = true) List<String> biomes,
                         @Options(optional = true) Weather weather,
                         @Options(optional = true) Time time) implements Loadable {

    /** No condition at all. */
    public static final Conditions NONE = new Conditions(null, null, null);

    /** Adds {@code minecraft:} to the biomes without a namespace. */
    public Conditions {
        biomes = biomes == null ? List.of() : biomes.stream()
                .map(biome -> biome.contains(":") ? biome : NamespacedKey.MINECRAFT + ":" + biome)
                .toList();
    }

    /**
     * Tells whether all the conditions are met at a location now.
     *
     * @param location the place of the breed or the mutation
     * @return true if it can happen
     */
    public boolean test(@NotNull Location location) {
        World world = location.getWorld();
        return (this.weather == null || this.weather.matches(world))
                && (this.time == null || this.time.matches(world))
                && (this.biomes.isEmpty() || this.biomes.contains(world.getBiome(location).getKey().toString()));
    }

    /**
     * Gets the biomes that the server does not have, because of a typo or a missing datapack.
     *
     * @return the ids of these biomes
     */
    public @NotNull List<String> unknownBiomes() {
        if (this.biomes.isEmpty()) {
            return List.of();
        }
        Registry<@NotNull Biome> registry = RegistryAccess.registryAccess().getRegistry(RegistryKey.BIOME);
        return this.biomes.stream()
                .filter(biome -> {
                    NamespacedKey key = NamespacedKey.fromString(biome);
                    return key == null || registry.get(key) == null;
                })
                .toList();
    }

    /**
     * The weather of a world. It is the same in every biome, even where it never rains.
     */
    public enum Weather {
        /** No rain and no thunder. */
        CLEAR,
        /** Rain, with or without thunder. */
        RAIN,
        /** A thunderstorm. */
        THUNDER;

        private boolean matches(World world) {
            return switch (this) {
                case CLEAR -> !world.hasStorm();
                case RAIN -> world.hasStorm();
                case THUNDER -> world.hasStorm() && world.isThundering();
            };
        }
    }

    /**
     * The time of a world, split as the {@code /time set day} and {@code /time set night} commands do.
     */
    public enum Time {
        /** From 0 to 12999. */
        DAY,
        /** From 13000 to 23999. */
        NIGHT;

        private static final long NIGHT_START = 13000;

        private boolean matches(World world) {
            return (world.getTime() < NIGHT_START) == (this == DAY);
        }
    }
}
