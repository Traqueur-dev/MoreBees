package fr.traqueur.morebees.machines;

import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.models.BeeType;
import fr.traqueur.morebees.api.serialization.Keys;
import fr.traqueur.morebees.api.settings.CentrifugeSettings;
import fr.traqueur.morebees.api.settings.GlobalSettings;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * What the combs give, with the items already built: a machine asks at each click and at each move of a hopper.
 *
 * @param key      where an item keeps its type of bee
 * @param contents by type of bee
 * @param extras   what every comb can give
 */
record Combs(NamespacedKey key, Map<String, Content> contents, List<Extra> extras) {

    /**
     * @param comb     the honeycomb, to recognize it
     * @param block    the honey block, to recognize it
     * @param resource what a comb gives
     * @param chance   the chance to get it
     * @param time     how many times longer it takes
     */
    record Content(ItemStack comb, ItemStack block, ItemStack resource, double chance, double time) {}

    record Extra(ItemStack item, double chance, @Nullable String consumes) {}

    record Comb(Content content, boolean isBlock) {}

    /** A mistake in one item is reported, and the others work. */
    static Combs read(BeePlugin plugin) {
        CentrifugeSettings settings = plugin.getSettings(CentrifugeSettings.class);
        GlobalSettings global = plugin.getSettings(GlobalSettings.class);

        Map<String, Content> contents = new HashMap<>();
        for (BeeType bee : global.bees()) {
            if (bee == BeeType.NORMAL) {
                continue;
            }
            CentrifugeSettings.BeeRule rule = settings.getRule(bee.type())
                    .orElseGet(() -> new CentrifugeSettings.BeeRule(bee.type(), 1, 1));
            try {
                contents.put(bee.type(), new Content(bee.honey(1, false), bee.honey(1, true), bee.productItem(),
                        rule.chance(), rule.time()));
            } catch (IllegalArgumentException e) {
                plugin.getSLF4JLogger().error("The centrifuges refuse the combs of bee '{}': {}", bee.type(), e.getMessage());
            }
        }

        List<Extra> extras = new ArrayList<>();
        for (CentrifugeSettings.ByProduct product : settings.byProducts()) {
            try {
                extras.add(new Extra(product.item().build(), product.chance(), product.consumes()));
            } catch (IllegalArgumentException e) {
                plugin.getSLF4JLogger().error("centrifuge.yml, by-products: {}", e.getMessage());
            }
        }

        for (CentrifugeSettings.BeeRule rule : settings.bees()) {
            if (!global.contains(rule.bee())) {
                plugin.getSLF4JLogger().warn("centrifuge.yml, bees: '{}' is not in config.yml", rule.bee());
            }
        }
        return new Combs(Keys.BEE_TYPE.key(), Map.copyOf(contents), List.copyOf(extras));
    }

    /** Eggs have a type of bee too: the material tells them apart. */
    Optional<Comb> find(ItemStack item) {
        String type = item.getPersistentDataContainer().get(this.key, PersistentDataType.STRING);
        Content content = type == null ? null : this.contents.get(type);
        if (content == null) {
            return Optional.empty();
        }
        if (content.comb().getType() == content.block().getType()) {
            // Custom items can share their material: only the whole item is sure
            return item.isSimilar(content.block()) ? Optional.of(new Comb(content, true))
                    : item.isSimilar(content.comb()) ? Optional.of(new Comb(content, false))
                    : Optional.empty();
        }
        // A comb harvested before a change of its name or its lore still works
        return item.getType() == content.block().getType() ? Optional.of(new Comb(content, true))
                : item.getType() == content.comb().getType() ? Optional.of(new Comb(content, false))
                : Optional.empty();
    }
}
