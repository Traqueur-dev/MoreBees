package fr.traqueur.morebees.models;

import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.models.BeeType;
import fr.traqueur.morebees.api.models.Beehive;
import fr.traqueur.morebees.api.models.Upgrade;
import fr.traqueur.morebees.api.serialization.Keys;
import fr.traqueur.morebees.api.serialization.datas.BeehiveDataType;
import fr.traqueur.morebees.api.settings.GlobalSettings;
import fr.traqueur.morebees.api.util.Util;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class BeehiveImpl implements Beehive {

    private final Map<BeeType, Integer> honeyCombCounts;
    private @NotNull Upgrade upgrade;
    private UUID upgradeId;

    public BeehiveImpl() {
        this.honeyCombCounts = new HashMap<>();
        this.upgrade = Upgrade.NONE;
        this.upgradeId = null;
    }

    public BeehiveImpl(Map<BeeType, Integer> honeyCombCounts, @NotNull Upgrade upgrade) {
        this.honeyCombCounts = honeyCombCounts;
        this.upgrade = upgrade;
        this.upgradeId = null;
    }

    /**
     * Computes how many items a harvest drops, rounded down.
     * BigDecimal keeps floating point errors from losing one (100 combs x 0.29 is 29, not 28).
     */
    public static int dropAmount(int storedCount, double productionMultiplier) {
        return BigDecimal.valueOf(productionMultiplier)
                .multiply(BigDecimal.valueOf(storedCount))
                .setScale(0, RoundingMode.FLOOR)
                .intValue();
    }

    @Override
    public @NotNull Upgrade getUpgrade() {
        return upgrade;
    }

    @Override
    public void setUpgrade(@NotNull Upgrade upgrade) {
        this.upgrade = upgrade;
    }

    @Override
    public UUID getUpgradeId() {
        return upgradeId;
    }

    @Override
    public void setUpgradeId(UUID upgradeId) {
        this.upgradeId = upgradeId;
    }

    @Override
    public Map<BeeType, Integer> getHoneyCombCounts() {
        return honeyCombCounts;
    }

    @Override
    public int getHoneyCombCount(@NotNull BeeType beeType) {
        return honeyCombCounts.getOrDefault(beeType, 0);
    }

    @Override
    public void addHoney(@NotNull BeeType beeType, int i) {
        honeyCombCounts.merge(beeType, i, Integer::sum);
    }

    @Override
    public void removeHoney(@NotNull BeeType beeType, int i) {
        honeyCombCounts.merge(beeType, -i, Integer::sum);
        if (honeyCombCounts.get(beeType) <= 0) {
            honeyCombCounts.remove(beeType);
        }
    }

    @Override
    public @NotNull ItemStack patch(@NotNull ItemStack item) {
        if (item.getType().isAir()) {
            return item;
        }

        ItemStack patchedItem = item.clone();
        patchedItem.editMeta(itemMeta -> {
            PersistentDataContainer container = itemMeta.getPersistentDataContainer();
            Keys.BEEHIVE.set(container, BeehiveDataType.INSTANCE, this);
            List<String> additionalLore = BeePlugin.getPlugin(BeePlugin.class).getSettings(GlobalSettings.class).beehiveLore();
            if(!this.upgrade.equals(Upgrade.NONE) && additionalLore != null) {
                itemMeta.lore(Util.parseLore(additionalLore, this.upgrade.formatters()));
            }
        });
        return patchedItem;
    }

}
