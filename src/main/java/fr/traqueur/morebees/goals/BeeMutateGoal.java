package fr.traqueur.morebees.goals;

import com.destroystokyo.paper.entity.ai.Goal;
import com.destroystokyo.paper.entity.ai.GoalKey;
import com.destroystokyo.paper.entity.ai.GoalType;
import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.managers.BeeManager;
import fr.traqueur.morebees.api.models.BeeType;
import fr.traqueur.morebees.api.settings.BreedSettings;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.entity.Bee;
import org.jetbrains.annotations.NotNull;

import java.util.EnumSet;

/**
 * Looks at the block right under a bee with nectar, each time the server runs the goals of the bee (every 2 ticks).
 * It never becomes active, so it takes nothing from the other goals.
 */
public class BeeMutateGoal implements Goal<@NotNull Bee> {

    // In server ticks: 5 seconds. A refused mutation must not be asked again at each pass.
    private static final int RETRY_TICKS = 100;

    private final BeePlugin plugin;
    private final Bee bee;
    private final BeeType beeType;
    private int nextTryTick;

    public BeeMutateGoal(BeePlugin plugin, Bee bee, BeeType beeType) {
        this.plugin = plugin;
        this.bee = bee;
        this.beeType = beeType;
    }

    @Override
    public boolean shouldActivate() {
        if (!this.bee.hasNectar() || Bukkit.getCurrentTick() < this.nextTryTick) {
            return false;
        }

        Location below = this.bee.getLocation().subtract(0, 1, 0);
        Block block = below.getBlock();
        if (block.isEmpty()) {
            return false;
        }
        this.plugin.getSettings(BreedSettings.class).getMutation(this.beeType, block).ifPresent(mutation -> {
            this.nextTryTick = Bukkit.getCurrentTick() + RETRY_TICKS;
            if (Math.random() < mutation.chance()) {
                this.plugin.getManager(BeeManager.class).mutate(this.bee, mutation, below);
            } else {
                // Without this the bee would try again at once: any chance would end up as a success
                this.bee.setHasNectar(false);
            }
        });
        return false;
    }

    @Override
    public @NotNull GoalKey<@NotNull Bee> getKey() {
        return GoalKey.of(Bee.class, new NamespacedKey(this.plugin, "mutate"));
    }

    @Override
    public @NotNull EnumSet<GoalType> getTypes() {
        return EnumSet.noneOf(GoalType.class);
    }
}
