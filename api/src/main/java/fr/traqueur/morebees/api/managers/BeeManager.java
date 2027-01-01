package fr.traqueur.morebees.api.managers;

import net.kyori.adventure.text.Component;
import fr.traqueur.morebees.api.Manager;
import fr.traqueur.morebees.api.models.BeeData;
import fr.traqueur.morebees.api.models.BeeType;
import fr.traqueur.morebees.api.models.Mutation;
import org.bukkit.Location;
import org.bukkit.entity.Bee;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/**
 * The BeeManager interface provides methods for managing bees in the MoreBees plugin.
 * It allows for retrieving bee types from items or entities, spawning bees, patching bees,
 * computing child types, feeding bees, and mutating them.
 */
public interface BeeManager extends Manager {

    /**
     * Registers the honey recipes of each bee type of {@code config.yml}.
     * Use {@link fr.traqueur.morebees.api.BeePlugin#reloadRecipes()} to register all the recipes again.
     */
    void registerRecipes();

    /**
     * Retrieves the BeeType from an ItemStack if it contains a bee egg.
     *
     * @param itemStack the ItemStack to check
     * @return an Optional containing the BeeType if found, otherwise empty
     */
    Optional<BeeType> getBeeTypeFromEgg(ItemStack itemStack);

    /**
     * Retrieves the BeeType from a LivingEntity if it is a bee.
     *
     * @param entity the LivingEntity to check
     * @return an Optional containing the BeeType if found, otherwise empty
     */
    Optional<BeeType> getBeeTypeFromEntity(LivingEntity entity);

    /**
     * Spawns a bee at the specified location with the given BeeType and spawn reason.
     *
     * @param location the location to spawn the bee
     * @param beeType the type of bee to spawn
     * @param reason the reason for spawning the bee
     * @param baby whether the bee should be a baby
     * @param nectar whether the bee should have nectar
     * @return true if the bee is in the world, false if the server or another plugin refused the spawn
     */
    boolean spawnBee(Location location, @NotNull BeeType beeType, CreatureSpawnEvent.SpawnReason reason, boolean baby, boolean nectar);

    /**
     * Spawns a bee as it was when a tool caught it, with its name.
     *
     * @param location the location to spawn the bee
     * @param bee      the data of the bee
     * @param reason   the reason for spawning the bee
     * @return true if the bee is in the world, false if the server or another plugin refused the spawn
     */
    boolean spawnBee(Location location, @NotNull BeeData bee, CreatureSpawnEvent.SpawnReason reason);

    /**
     * Gets the name that a player, a command or another plugin gave to a bee.
     *
     * @param bee the bee
     * @return the name, or empty if the bee has no name or only the one of its type
     */
    Optional<Component> getGivenName(@NotNull Bee bee);

    /**
     * Patches a bee with the specified BeeType.
     * <p>
     * Patch a bee to apply all goals and properties of the BeeType to the bee.
     * With an unknown type, the bee gets the goals of a normal one and keeps its name and its model.
     * </p>
     * <p>
     * The display name of the type is only given to a bee without a name, or with a name that an earlier patch gave.
     * A name given by a player, a command or another plugin is kept.
     * </p>
     * @param bee the bee to patch
     * @param beeType the BeeType to apply to the bee
     */
    void patchBee(Bee bee, @NotNull BeeType beeType);

    /**
     * Patches every loaded bee again with its own type, so that it follows the current settings.
     */
    void patchBees();

    /**
     * Computes the child type of bee based on its parents' types.
     * The child never gets an unknown type: it gets the one of the other parent, or the normal one.
     *
     * @param mother the BeeType of the mother
     * @param father the BeeType of the father
     * @param location where the bees breed, for the conditions of the breeds
     * @return the computed child BeeType
     */
    @NotNull BeeType computeChildType(@NotNull BeeType mother, @NotNull BeeType father, @NotNull Location location);

    /**
     * Tells whether feeding this bee does something now: it is a baby whose age is not locked, or an adult that can
     * breed and is not already in love.
     *
     * @param bee the bee to check
     * @return true if {@link #feed(Player, Bee)} would do something
     */
    boolean canFeed(@NotNull Bee bee);

    /**
     * Feeds a bee by a player: a baby grows faster, an adult enters love mode. Both show the particles of Minecraft.
     * Nothing happens when {@link #canFeed(Bee)} is false. It does not look at items: the caller checks the food and
     * takes it.
     *
     * @param player the player feeding the bee
     * @param bee the bee to be fed
     */
    void feed(@NotNull Player player, Bee bee);

    /**
     * Mutates a bee to a new location with the specified mutation, whatever its chance and its conditions: the block is
     * removed, the bee loses its nectar and the egg of the child is dropped.
     * Nothing happens if the child of the mutation is not in the settings, if the block contains items, or if another
     * plugin cancels the {@link fr.traqueur.morebees.api.events.BeeMutateEvent} or the
     * {@link org.bukkit.event.entity.EntityChangeBlockEvent} of the bee.
     *
     * @param bee the bee to mutate
     * @param mutation the mutation to apply
     * @param location the location to mutate the bee to
     */
    void mutate(Bee bee, Mutation mutation, Location location);
}
