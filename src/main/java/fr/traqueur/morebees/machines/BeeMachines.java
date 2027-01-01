package fr.traqueur.morebees.machines;

import fr.traqueur.ingenia.api.Hook;
import fr.traqueur.ingenia.api.Ingenia;
import fr.traqueur.ingenia.api.MachineLoader;
import fr.traqueur.ingenia.api.MachineType;
import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.hooks.ItemProviderHook;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * The machines of the {@code machines} folder. {@code processor: combs} makes one a centrifuge.
 */
public final class BeeMachines {

    private final BeePlugin plugin;
    private final Ingenia ingenia;
    private final MachineLoader loader;
    /** Where Ingenia writes the key of a machine on its item. */
    private final NamespacedKey marker;
    private Combs combs;
    private List<MachineType> types = List.of();

    public BeeMachines(BeePlugin plugin) {
        this.plugin = plugin;
        this.ingenia = Ingenia.create(plugin);
        this.ingenia.registerProcessor("combs", options -> CombProcessor.of(this.combs, options));
        this.loader = this.ingenia.createLoader().addFolder("machines");
        this.marker = new NamespacedKey(plugin, "machine");
    }

    /**
     * Lets the machines use the items and the blocks of another plugin, as {@code <plugin>:<id>}.
     */
    public void registerHook(String pluginName, ItemProviderHook provider) {
        this.ingenia.registerHook(new ProviderHook(pluginName, provider));
    }

    /**
     * Reads the files, the first time or again. The machines already placed follow and keep their items.
     */
    public void load() {
        this.combs = Combs.read(this.plugin);
        this.types = this.loader.load().loaded();
    }

    public Optional<MachineType> get(String id) {
        return this.types.stream().filter(type -> type.key().getKey().equalsIgnoreCase(id)).findFirst();
    }

    public List<String> ids() {
        return this.types.stream().map(type -> type.key().getKey()).toList();
    }

    /**
     * Finds the machine an item places, even when the item was renamed or has the data of another plugin.
     */
    public Optional<MachineType> from(ItemStack item) {
        String key = item.getPersistentDataContainer().get(this.marker, PersistentDataType.STRING);
        return this.types.stream().filter(type -> type.key().toString().equals(key)).findFirst();
    }

    public boolean isMachine(@Nullable ItemStack item) {
        return item != null && this.from(item).isPresent();
    }

    /** Closes the menus and saves the machines. */
    public void close() {
        this.ingenia.close();
    }

    private record ProviderHook(String name, ItemProviderHook provider) implements Hook {

        @Override
        public @Nullable ItemStack item(String id) {
            return this.provider.getItemFromId(id);
        }

        @Override
        public boolean matches(String id, ItemStack item) {
            return id.equals(this.provider.getItemName(item));
        }

        @Override
        public boolean matches(String id, Block block) {
            return id.equals(this.provider.getBlockName(block));
        }

        @Override
        public void remove(Block block) {
            this.provider.removeBlock(block);
        }
    }
}
