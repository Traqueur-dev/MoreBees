package fr.traqueur.morebees.api.models;

import fr.traqueur.morebees.api.Messages;
import fr.traqueur.morebees.api.serialization.Keys;
import fr.traqueur.morebees.api.serialization.datas.UpgradeDataType;
import fr.traqueur.morebees.api.settings.ItemStackWrapper;
import fr.traqueur.morebees.api.util.Formatter;
import fr.traqueur.structura.api.Loadable;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record Upgrade(String id, ItemStackWrapper item, int maxBees, double productionMultiplier, boolean produceBlocks) implements Loadable {

    public static Upgrade NONE = new Upgrade("none", ItemStackWrapper.EMPTY, 3, 1.0, false);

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

    public @NotNull ItemStack build() {
        ItemStack itemStack = item.build(this.formatters());
        itemStack.editMeta(meta -> {
            PersistentDataContainer container = meta.getPersistentDataContainer();
            Keys.UPGRADE_ID.set(container, UpgradeDataType.INSTANCE, this);
        });
        return itemStack;
    }

}
