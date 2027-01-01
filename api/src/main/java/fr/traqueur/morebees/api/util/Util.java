package fr.traqueur.morebees.api.util;

import fr.traqueur.morebees.api.hooks.Hook;
import fr.traqueur.morebees.api.hooks.ItemProviderHook;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.function.BiConsumer;

/**
 * Utility class providing various helper methods for the MoreBees API.
 * This class includes methods for handling optional values, validating blocks,
 * retrieving items by ID, parsing lore, and giving items to players.
 */
public class Util {

    private static final Logger LOGGER = LoggerFactory.getLogger("MoreBees");

    /**
     * Checks if both optional values are present and applies the given consumer to them.
     *
     * @param a        the first optional value
     * @param b        the second optional value
     * @param consumer the consumer to apply if both values are present
     * @param <A>      the type of the first optional value
     * @param <B>      the type of the second optional value
     */
    public static <A,B> void ifBothPresent(Optional<A> a, Optional<B> b, BiConsumer<A, B> consumer) {
        if (a.isPresent() && b.isPresent()) {
            consumer.accept(a.get(), b.get());
        }
    }

    /**
     * Checks if the given block is valid based on the provided list of valid types.
     *
     * @param block       the block to check
     * @param validTypes  a list of valid block types
     * @return true if the block is valid, false otherwise
     */
    public static boolean isValidBlock(Block block, List<String> validTypes) {
        // Bees read thousands of blocks when they search a flower: no stream and no copy of the hooks here.
        for (Hook hook : Hook.HOOKS) {
            if (hook instanceof ItemProviderHook provider) {
                String customName = provider.getBlockName(block);
                if (customName != null) {
                    return validTypes.contains(customName);
                }
            }
        }
        return validTypes.contains(block.getType().name());
    }

    /**
     * Retrieves an ItemStack from the given ID, using registered ItemProviderHooks.
     * If no hook provides the item, it defaults to creating an ItemStack from the Material.
     *
     * @param id the ID of the item
     * @return the ItemStack corresponding to the ID
     * @throws IllegalArgumentException if no hook knows the ID and it is not a Material
     */
    public static ItemStack getItemFromId(String id) {
        Set<ItemProviderHook> hooks = Hook.getByClass(ItemProviderHook.class);
        return hooks.stream()
                .map(hook -> itemFromHook(hook, id))
                .filter(Objects::nonNull)
                .findFirst()
                .orElseGet(() -> ItemStack.of(vanillaMaterial(id)));
    }

    private static ItemStack itemFromHook(ItemProviderHook hook, String id) {
        try {
            return hook.getItemFromId(id);
        } catch (LinkageError e) {
            // The API of the plugin changed: stop using this hook instead of failing on every item.
            Hook.HOOKS.remove(hook);
            LOGGER.error("{} is disabled, check the version of its plugin: {}", hook.getClass().getSimpleName(), e.toString());
            return null;
        }
    }

    private static Material vanillaMaterial(String id) {
        Material material = Material.getMaterial(id);
        if (material == null) {
            throw new IllegalArgumentException("unknown item id '" + id + "' (not a Material, and no item plugin provides it)");
        }
        return material;
    }

    /**
     * Parses a list of lore strings into a list of Adventure Components.
     * Each line is formatted using the provided formatters, split by new lines,
     * and parsed into components with italic text decoration disabled.
     *
     * @param lore       the list of lore strings to parse
     * @param formatters optional formatters to apply to each line
     * @return a list of parsed Adventure Components
     */
    public static List<Component> parseLore(List<String> lore, Formatter... formatters) {
        return lore.stream()
                .map(line -> Formatter.format(line, formatters))
                .filter(Objects::nonNull)
                .flatMap(line -> Arrays.stream(line.split("\n")))
                .filter(s -> !s.isEmpty())
                .map(MiniMessageHelper::parse)
                .map(component -> component.decoration(TextDecoration.ITALIC, false))
                .toList();
    }

    /**
     * Gives an item to a player, dropping it at the player's location if the inventory is full.
     *
     * @param player   the player to give the item to
     * @param toGive   the ItemStack to give
     */
    public static void giveItem(Player player, @NotNull ItemStack toGive) {
        player.getInventory().addItem(toGive).forEach((slot, item) -> {
            Item itemDropped = player.getWorld().dropItem(player.getLocation(), item);
            itemDropped.setOwner(player.getUniqueId());
        });
    }
}
