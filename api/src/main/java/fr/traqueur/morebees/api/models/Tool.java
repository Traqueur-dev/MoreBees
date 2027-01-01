package fr.traqueur.morebees.api.models;

import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.Messages;
import fr.traqueur.morebees.api.serialization.Keys;
import fr.traqueur.morebees.api.serialization.datas.ToolDataType;
import fr.traqueur.morebees.api.settings.GlobalSettings;
import fr.traqueur.morebees.api.settings.ItemStackWrapper;
import fr.traqueur.morebees.api.util.Formatter;
import fr.traqueur.morebees.api.util.Util;
import net.kyori.adventure.text.Component;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Supplier;

/**
 * The tools that catch bees.
 */
public enum Tool {
        /** The bee box, which takes as many bees as {@code bee-box-size}. */
        BEE_BOX(() -> BeePlugin.getPlugin(BeePlugin.class).getSettings(GlobalSettings.class).beeBoxSize(),
                () ->  BeePlugin.getPlugin(BeePlugin.class).getSettings(GlobalSettings.class).beeBox(),
                "bees",
                (placeholder, bees) -> {
                    String template = Messages.BEE_BOX_CONTENT.raw();
                    Map<BeeType, Long> beeCount = new HashMap<>();

                    boolean find = false;
                    for (BeeData bee : bees) {
                        BeeType type = bee.type();
                        for (Map.Entry<BeeType, Long> beeTypeLongEntry : beeCount.entrySet()) {
                            BeeType key = beeTypeLongEntry.getKey();
                            if(key.type().equals(type.type())) {
                                beeCount.merge(key, 1L, Long::sum);
                                find = true;
                                break;
                            }
                        }

                        if(!find) {
                            beeCount.put(type, 1L);
                        }
                        find = false;
                    }

                    StringBuilder builder = new StringBuilder();
                    beeCount.forEach((type, count) -> {
                        if (!builder.isEmpty()) {
                            builder.append("\n");
                        }
                        builder.append(Formatter.format(template, Formatter.all("beetype", type.displayName(), "amount", count)));
                    });

                    if (builder.isEmpty()) {
                        builder.append(Messages.EMPTY_BEE_BOX.raw());
                    }

                    return Formatter.all(placeholder, builder.toString());
                }),

        /** The bee jar, for one bee. */
        BEE_JAR(() -> 1,
                () ->  BeePlugin.getPlugin(BeePlugin.class).getSettings(GlobalSettings.class).beeJar(),
                "bee",
                (placeholder, bees) -> {
                    String template = Messages.BEE_JAR_CONTENT.raw();

                    if(bees.isEmpty())
                        return Formatter.all(placeholder, Messages.EMPTY_BEE_JAR.raw());

                    String row = Formatter.format(template, Formatter.all("beetype", bees.stream().map(BeeData::type).toList().getFirst().displayName()));

                    return Formatter.all(placeholder, row);
                });

        /** What the strings of the bees start with, in the custom model data. */
        private static final String BEE_PREFIX = "morebees:";

        private final Supplier<Integer> maxBees;
        private final Supplier<ItemStackWrapper> itemStackSupplier;
        private final BiFunction<String, List<BeeData>, Formatter[]> formatters;
        private final String placeholder;

        Tool(Supplier<Integer> maxBees, Supplier<ItemStackWrapper> itemStackSupplier, String placeholder, BiFunction<String,List<BeeData>, Formatter[]> formatters) {
            this.maxBees = maxBees;
            this.itemStackSupplier = itemStackSupplier;
            this.placeholder = placeholder;
            this.formatters = formatters;
        }

        /**
         * Gets how many bees this tool takes.
         *
         * @return the number of bees
         */
        public int maxBees() {
            return this.maxBees.get();
        }

        /**
         * Builds the item of this tool. It only shows the bees, see {@link #show}: use
         * {@link fr.traqueur.morebees.api.managers.ToolsManager#catchBee} to put a bee inside.
         *
         * @param bees the bees to show
         * @return the item
         */
        public @NotNull ItemStack itemStack(List<BeeData> bees) {
            ItemStackWrapper itemStackWrapper = itemStackSupplier.get();
            ItemStack itemStack = itemStackWrapper.build(this.formatters.apply(this.placeholder, bees));
            itemStack.editMeta(meta -> {
                PersistentDataContainer container = meta.getPersistentDataContainer();
                Keys.TOOL_ID.set(container, ToolDataType.INSTANCE, this);
                this.showToPacks(meta, bees);
            });
            return itemStack;
        }

        /**
         * Shows bees on an item of this tool: in its lore, and in its custom model data for the resource packs.
         * There, the first flag, color and string are the ones of the first bee, and so on: {@code true},
         * {@link BeeType#tint()} and {@code morebees:<type>}. What the item had before moves after them, and its floats,
         * which hold the {@code model-id}, do not change.
         *
         * @param item the item, which keeps its other data
         * @param bees the bees to show
         */
        public void show(ItemStack item, List<BeeData> bees) {
            List<Component> lore = this.lore(bees);
            item.editMeta(meta -> {
                meta.lore(lore);
                this.showToPacks(meta, bees);
            });
        }

        private void showToPacks(ItemMeta meta, List<BeeData> bees) {
            CustomModelDataComponent data = meta.getCustomModelDataComponent();
            int shown = (int) data.getStrings().stream().takeWhile(string -> string.startsWith(BEE_PREFIX)).count();
            List<BeeType> types = bees.stream().map(BeeData::type).toList();

            data.setFlags(this.replaceFirst(data.getFlags(), shown, types.stream().map(type -> true).toList()));
            data.setColors(this.replaceFirst(data.getColors(), shown, types.stream().map(BeeType::tint).toList()));
            data.setStrings(this.replaceFirst(data.getStrings(), shown, types.stream().map(type -> BEE_PREFIX + type.type()).toList()));

            // Without anything left, the item is the same as one that never had this data, so they stack together
            boolean empty = data.getFloats().isEmpty() && data.getFlags().isEmpty() && data.getColors().isEmpty() && data.getStrings().isEmpty();
            meta.setCustomModelDataComponent(empty ? null : data);
        }

        private <T> List<T> replaceFirst(List<T> values, int count, List<T> by) {
            List<T> replaced = new ArrayList<>(by);
            replaced.addAll(values.subList(Math.min(count, values.size()), values.size()));
            return replaced;
        }

        /**
         * Builds the lore of this tool.
         *
         * @param bees the bees to show
         * @return the lines
         */
        public @NotNull List<Component> lore(List<BeeData> bees) {
            List<String> lore = this.itemStackSupplier.get().lore();
            if(lore == null) {
                return List.of();
            }
            return Util.parseLore(lore, this.formatters.apply(this.placeholder, bees));
        }
    }