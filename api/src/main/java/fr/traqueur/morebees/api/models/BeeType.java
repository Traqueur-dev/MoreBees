package fr.traqueur.morebees.api.models;

import fr.traqueur.morebees.api.hooks.Hook;
import fr.traqueur.morebees.api.hooks.ItemProviderHook;
import fr.traqueur.morebees.api.serialization.Keys;
import fr.traqueur.morebees.api.serialization.datas.BeeTypeDataType;
import fr.traqueur.morebees.api.settings.ItemStackWrapper;
import fr.traqueur.morebees.api.util.MiniMessageHelper;
import fr.traqueur.morebees.api.util.Util;
import fr.traqueur.structura.annotations.Options;
import fr.traqueur.structura.api.Loadable;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * A type of bee, as written in {@code config.yml}.
 *
 * @param type        the id
 * @param modelId     the custom model data of the egg, or null
 * @param displayName the name in MiniMessage
 * @param foods       the names of the items it eats
 * @param flowers     the names of the blocks where it takes nectar
 * @param product     what its honey gives, or null for {@link #NORMAL} and unknown types
 * @param model       the id of its 3D model in ModelEngine or BetterModel, or null
 * @param color       the color of the bee in a jar or a box, such as {@code #FFAA00} or {@code gold}, or null for the one of its name
 */
public record BeeType(String type,
                      @Options(optional = true) Integer modelId,
                      String displayName,
                      List<String> foods,
                      List<String> flowers,
                      Product product,
                      @Options(optional = true) String model,
                      @Options(optional = true) @Nullable String color) implements Loadable {

    private static final Logger LOGGER = LoggerFactory.getLogger("MoreBees");


    /**
     * What the honey of a bee gives.
     *
     * @param honey      the honeycomb
     * @param honeyBlock the honey block
     * @param additional the item crafted from a honeycomb
     */
    public record Product(ItemStackWrapper honey, ItemStackWrapper honeyBlock, ItemStackWrapper additional) implements Loadable {}

    /** The bee of Minecraft. It is always there, and it has no product. */
    public static final BeeType NORMAL = new BeeType("normal", null, "Bee", List.of(), List.of(), null, null, "#F7C52E");

    /**
     * Warns in the console about a type without food or flowers.
     *
     * @throws IllegalArgumentException if the color cannot be read
     */
    public BeeType {
        if (color != null && this.parseColor(color) == null) {
            throw new IllegalArgumentException("Unknown color '" + color + "': write it like '#FFAA00' or 'gold'.");
        }
        if(foods.isEmpty() && product != null && !type.equalsIgnoreCase("normal")) {
            LOGGER.warn("No foods defined for the bee type {}", type);
        }
        if(flowers.isEmpty() && product != null && !type.equalsIgnoreCase("normal")) {
            LOGGER.warn("No flowers defined for the bee type {}", type);
        }
    }

    /**
     * Creates the type read for an id that is not in {@code config.yml}.
     * It only keeps the id, so that saving it again loses nothing, and its bees behave like {@link #NORMAL} ones.
     *
     * @param type the id found in the saved data
     * @return a type for which {@link #isUnknown()} is true
     */
    public static BeeType unknown(@NotNull String type) {
        return new BeeType(type, null, type, List.of(), List.of(), null, null, null);
    }

    /**
     * Tells whether this type is missing from {@code config.yml}: it was renamed or removed after some data was saved.
     * Such a type has an id but no product: {@link #honey(int, boolean)} and {@link #productItem()} cannot be used.
     *
     * @return true if only the id of this type is known
     */
    public boolean isUnknown() {
        return product == null && !this.equals(NORMAL);
    }

    /**
     * Gets the color of this bee, for the resource packs that show it in a jar or a box: {@link #color()},
     * or the first color of its name, or the one of {@link #NORMAL}.
     *
     * @return the color
     */
    public @NotNull Color tint() {
        TextColor tint = color != null ? this.parseColor(color) : this.firstColor(MiniMessageHelper.parse(displayName));
        return tint == null ? NORMAL.tint() : Color.fromRGB(tint.value());
    }

    /**
     * Builds the additional product of this type.
     *
     * @return the item
     * @throws IllegalStateException if this type is unknown, see {@link #isUnknown()}
     */
    public @NotNull ItemStack productItem() {
        this.requireKnown();
        return product.additional().build();
    }

    /**
     * Builds the spawn egg of this type.
     *
     * @return the item
     */
    public @NotNull ItemStack egg() {
        ItemStack item = ItemStack.of(Material.BEE_SPAWN_EGG);
        if(this.equals(NORMAL)) {
            return item;
        }

        item.editMeta(meta -> {
            meta.itemName(MiniMessageHelper.parse(displayName + " Egg<reset>"));
            PersistentDataContainer container = meta.getPersistentDataContainer();
            Keys.BEE_TYPE.set(container, BeeTypeDataType.INSTANCE, this);
            if(modelId != null && modelId > 0) {
                meta.setCustomModelData(modelId);
            }
        });
        return item;
    }

    /**
     * Builds the honeycombs, or the honeycomb blocks, of this type.
     *
     * @param amount the amount of the stack
     * @param block  true for blocks, false for combs
     * @return the item
     * @throws IllegalStateException if this type is unknown, see {@link #isUnknown()}
     */
    public @NotNull ItemStack honey(int amount, boolean block) {
        this.requireKnown();
        if(this.equals(NORMAL)) {
            Material material = block ? Material.HONEYCOMB_BLOCK : Material.HONEYCOMB;
            return ItemStack.of(material, amount);
        }

        ItemStackWrapper honeyItem = block ? product.honeyBlock() : product.honey();
        ItemStack item = honeyItem.build();
        item.setAmount(amount);
        item.editMeta(meta -> {
            PersistentDataContainer container = meta.getPersistentDataContainer();
            Keys.BEE_TYPE.set(container, BeeTypeDataType.INSTANCE, this);
        });
        return item;
    }

    /**
     * Tells whether a bee of this type eats an item.
     *
     * @param item the item
     * @return true if it is one of its foods
     */
    public boolean isFood(@NotNull ItemStack item) {
        Material type = item.getType();

        if(this.equals(NORMAL) || this.isUnknown()) {
            return Tag.FLOWERS.isTagged(type);
        }

        Set<ItemProviderHook> hooks = Hook.getByClass(ItemProviderHook.class);
        String itemName = hooks.stream().map(hook -> hook.getItemName(item)).filter(Objects::nonNull).findFirst().orElse(type.name());
        return foods.contains(itemName);
    }

    /**
     * Tells whether a bee of this type takes nectar from a block.
     *
     * @param block the block
     * @return true if it is one of its flowers
     */
    public boolean isFlower(Block block) {
        if(this.equals(NORMAL) || this.isUnknown()) {
            return Tag.FLOWERS.isTagged(block.getType());
        }

       return Util.isValidBlock(block, flowers);
    }

    private @Nullable TextColor parseColor(String color) {
        return color.startsWith("#") ? TextColor.fromCSSHexString(color) : NamedTextColor.NAMES.value(color);
    }

    private @Nullable TextColor firstColor(Component text) {
        if (text.color() != null) {
            return text.color();
        }
        return text.children().stream().map(this::firstColor).filter(Objects::nonNull).findFirst().orElse(null);
    }

    private void requireKnown() {
        if (this.isUnknown()) {
            throw new IllegalStateException("The bee type '" + type + "' is not in config.yml");
        }
    }
}
