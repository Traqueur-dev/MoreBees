package fr.traqueur.morebees.api.models;

import org.bukkit.Material;
import net.kyori.adventure.text.Component;
import fr.traqueur.morebees.api.Messages;
import fr.traqueur.morebees.api.serialization.Keys;
import fr.traqueur.morebees.api.serialization.datas.UpgradeDataType;
import fr.traqueur.morebees.api.settings.ItemStackWrapper;
import fr.traqueur.morebees.api.util.Formatter;
import fr.traqueur.structura.annotations.Options;
import fr.traqueur.structura.api.Loadable;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * An upgrade of a beehive, as written in {@code upgrades.yml}.
 *
 * @param id                   the id
 * @param item                 the item, or null for an unknown upgrade
 * @param maxBees              how many bees the hive takes
 * @param productionMultiplier what multiplies the harvest with shears
 * @param produceBlocks        whether the harvest gives honey blocks
 * @param display              how the item is shown on the hive, {@link UpgradeDisplay#DEFAULT} if it is not given
 */
public record Upgrade(String id,
                      ItemStackWrapper item,
                      int maxBees,
                      double productionMultiplier,
                      boolean produceBlocks,
                      @Options(optional = true) UpgradeDisplay display) implements Loadable {

    /** A hive without upgrade. */
    public static final Upgrade NONE = new Upgrade("none", ItemStackWrapper.EMPTY, 3, 1.0, false);

    /**
     * Uses the default display when there is none.
     */
    public Upgrade {
        display = display == null ? UpgradeDisplay.DEFAULT : display;
    }

    /**
     * Creates an upgrade shown as a small icon.
     *
     * @param id                   the id
     * @param item                 the item, or null for an unknown upgrade
     * @param maxBees              how many bees the hive takes
     * @param productionMultiplier what multiplies the harvest with shears
     * @param produceBlocks        whether the harvest gives honey blocks
     */
    public Upgrade(String id, ItemStackWrapper item, int maxBees, double productionMultiplier, boolean produceBlocks) {
        this(id, item, maxBees, productionMultiplier, produceBlocks, UpgradeDisplay.DEFAULT);
    }

    /**
     * Creates the upgrade read for an id that is not in {@code upgrades.yml}.
     * It only keeps the id, so that saving it again loses nothing, and its hive behaves like one without upgrade.
     *
     * @param id the id found in the saved data
     * @return an upgrade for which {@link #isUnknown()} is true
     */
    public static Upgrade unknown(@NotNull String id) {
        return new Upgrade(id, null, NONE.maxBees(), NONE.productionMultiplier(), NONE.produceBlocks());
    }

    /**
     * Tells whether this upgrade is missing from {@code upgrades.yml}: it was renamed or removed after some data was
     * saved. Such an upgrade has an id but no item: {@link #build()} gives a paper that keeps its id.
     *
     * @return true if only the id of this upgrade is known
     */
    public boolean isUnknown() {
        return item == null;
    }

    /**
     * Gets the placeholders for the lore of the upgrade: max-bees, production-multiplier and produce-blocks.
     *
     * @return the placeholders
     */
    public Formatter[] formatters() {
        return Formatter.all(
                "max-bees", maxBees,
                "production-multiplier", productionMultiplier,
                "produce-blocks", produceBlocks ? Messages.PRODUCE_BLOCKS_YES.raw() : Messages.PRODUCE_BLOCKS_NO.raw()
        );
    }

    /**
     * Computes how many items a harvest drops with this upgrade, rounded down.
     * BigDecimal keeps floating point errors from losing one (100 combs x 0.29 is 29, not 28).
     *
     * @param storedCount the number of combs stored in the beehive
     * @return the number of items to drop
     */
    public int dropAmount(int storedCount) {
        return BigDecimal.valueOf(productionMultiplier)
                .multiply(BigDecimal.valueOf(storedCount))
                .setScale(0, RoundingMode.FLOOR)
                .intValue();
    }

    /**
     * Builds the item of this upgrade. For an unknown one, it is a paper with the id as name: it works as the upgrade
     * once the id is back in {@code upgrades.yml}.
     *
     * @return the item
     */
    public @NotNull ItemStack build() {
        ItemStack itemStack = this.isUnknown() ? ItemStack.of(Material.PAPER) : item.build(this.formatters());
        itemStack.editMeta(meta -> {
            if (this.isUnknown()) {
                meta.itemName(Component.text(id));
            }
            PersistentDataContainer container = meta.getPersistentDataContainer();
            Keys.UPGRADE_ID.set(container, UpgradeDataType.INSTANCE, this);
        });
        return itemStack;
    }

}
