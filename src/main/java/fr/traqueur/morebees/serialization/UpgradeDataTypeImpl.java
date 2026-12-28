package fr.traqueur.morebees.serialization;

import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.models.Upgrade;
import fr.traqueur.morebees.api.serialization.datas.UpgradeDataType;
import fr.traqueur.morebees.api.settings.UpgradeSettings;
import org.bukkit.persistence.PersistentDataAdapterContext;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class UpgradeDataTypeImpl extends UpgradeDataType {

    public static void init(BeePlugin plugin) {
        UpgradeDataType.INSTANCE = new UpgradeDataTypeImpl(plugin);
    }

    private final BeePlugin plugin;
    // Missing ids, with the settings they were reported for: a reload brings new settings, so it reports them again
    private final Map<String, UpgradeSettings> reported = new ConcurrentHashMap<>();

    private UpgradeDataTypeImpl(BeePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String toPrimitive(@NotNull Upgrade complex, @NotNull PersistentDataAdapterContext context) {
        return complex.id();
    }

    @Override
    public @NotNull Upgrade fromPrimitive(@NotNull String primitive, @NotNull PersistentDataAdapterContext context) {
        if (primitive.equals(Upgrade.NONE.id())) {
            return Upgrade.NONE;
        }
        UpgradeSettings settings = this.plugin.getSettings(UpgradeSettings.class);
        return settings.getUpgrade(primitive).orElseGet(() -> this.unknown(primitive, settings));
    }

    private Upgrade unknown(String id, UpgradeSettings settings) {
        if (this.reported.put(id, settings) != settings) {
            this.plugin.getSLF4JLogger().warn("The upgrade '{}' is not in upgrades.yml. Its hives and items keep it, but it has no effect. Put it back in 'upgrades' to use it again.", id);
        }
        return Upgrade.unknown(id);
    }
}
