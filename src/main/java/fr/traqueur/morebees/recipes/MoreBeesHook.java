package fr.traqueur.morebees.recipes;

import fr.traqueur.ingenia.api.MachineType;
import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.models.Tool;
import fr.traqueur.morebees.api.models.Upgrade;
import fr.traqueur.morebees.api.serialization.Keys;
import fr.traqueur.morebees.api.serialization.datas.ToolDataType;
import fr.traqueur.morebees.api.serialization.datas.UpgradeDataType;
import fr.traqueur.morebees.api.settings.UpgradeSettings;
import fr.traqueur.morebees.machines.BeeMachines;
import fr.traqueur.recipes.api.Hook;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Gives the tools, the upgrades and the machines to the recipe files, as {@code morebees:<id>}.
 */
public record MoreBeesHook(BeePlugin plugin, BeeMachines machines) implements Hook {

    @Override
    public @NotNull String name() {
        return this.plugin.getName();
    }

    @Override
    public @Nullable ItemStack item(@NotNull String id, @Nullable Player player) {
        return this.getTool(id)
                .map(tool -> tool.itemStack(List.of()))
                .or(() -> this.plugin.getSettings(UpgradeSettings.class).getUpgrade(id).map(Upgrade::build))
                .or(() -> this.machines.get(id).map(MachineType::item))
                .orElse(null);
    }

    @Override
    public boolean matches(@NotNull String id, @NotNull ItemStack item) {
        PersistentDataContainer container = item.getItemMeta().getPersistentDataContainer();
        Optional<Tool> tool = this.getTool(id);
        if (tool.isPresent()) {
            return Keys.TOOL_ID.get(container, ToolDataType.INSTANCE).equals(tool);
        }
        return Keys.UPGRADE_ID.get(container, UpgradeDataType.INSTANCE)
                .filter(upgrade -> upgrade.id().equalsIgnoreCase(id))
                .isPresent()
                || this.machines.from(item).filter(machine -> machine.key().getKey().equalsIgnoreCase(id)).isPresent();
    }

    private Optional<Tool> getTool(String id) {
        return Arrays.stream(Tool.values())
                .filter(tool -> tool.name().equalsIgnoreCase(id))
                .findFirst();
    }
}
