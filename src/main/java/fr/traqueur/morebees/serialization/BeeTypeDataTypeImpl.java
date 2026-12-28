package fr.traqueur.morebees.serialization;

import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.models.BeeType;
import fr.traqueur.morebees.api.serialization.datas.BeeTypeDataType;
import fr.traqueur.morebees.api.settings.GlobalSettings;
import org.bukkit.persistence.PersistentDataAdapterContext;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class BeeTypeDataTypeImpl extends BeeTypeDataType {

    public static void init(@NotNull BeePlugin plugin) {
        BeeTypeDataType.INSTANCE = new BeeTypeDataTypeImpl(plugin);
    }

    private final BeePlugin plugin;
    // Missing ids, with the settings they were reported for: a reload brings new settings, so it reports them again
    private final Map<String, GlobalSettings> reported = new ConcurrentHashMap<>();

    private BeeTypeDataTypeImpl(@NotNull BeePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String toPrimitive(@NotNull BeeType complex, @NotNull PersistentDataAdapterContext context) {
        return complex.type();
    }

    @Override
    public @NotNull BeeType fromPrimitive(@NotNull String primitive, @NotNull PersistentDataAdapterContext context) {
        if (primitive.equals(BeeType.NORMAL.type())) {
            return BeeType.NORMAL;
        }
        GlobalSettings settings = this.plugin.getSettings(GlobalSettings.class);
        return settings.getBeeType(primitive).orElseGet(() -> this.unknown(primitive, settings));
    }

    private BeeType unknown(String type, GlobalSettings settings) {
        if (this.reported.put(type, settings) != settings) {
            this.plugin.getSLF4JLogger().warn("The bee type '{}' is not in config.yml. Its bees, honey and eggs are kept, and its bees behave like normal ones. Put it back in 'bees' to use them again.", type);
        }
        return BeeType.unknown(type);
    }
}
