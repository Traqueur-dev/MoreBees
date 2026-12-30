package fr.traqueur.morebees.goals;

import com.destroystokyo.paper.entity.ai.Goal;
import com.destroystokyo.paper.entity.ai.GoalKey;
import com.destroystokyo.paper.entity.ai.GoalType;
import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.managers.BeeManager;
import fr.traqueur.morebees.api.models.BeeType;
import fr.traqueur.morebees.api.settings.BreedSettings;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Bee;
import org.jetbrains.annotations.NotNull;

import java.util.EnumSet;
import java.util.Optional;

/**
 * Looks at the block under a bee with nectar, each time the server runs the goals of the bee (every 2 ticks).
 * It never becomes active, so it takes nothing from the other goals: a player can guide the bee with its food.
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

        Block block = blockUnder(this.bee.getLocation().getBlock()).orElse(null);
        if (block == null) {
            return false;
        }
        this.plugin.getSettings(BreedSettings.class).getMutation(this.beeType, block).ifPresent(mutation -> {
            this.nextTryTick = Bukkit.getCurrentTick() + RETRY_TICKS;
            if (Math.random() < mutation.chance()) {
                this.plugin.getManager(BeeManager.class).mutate(this.bee, mutation, block.getLocation().toCenterLocation());
            } else {
                // Without this the bee would try again at once: any chance would end up as a success
                this.bee.setHasNectar(false);
            }
        });
        return false;
    }

    // A bee that follows a player does not fly at an exact height: one block of air under it is accepted.
    static Optional<Block> blockUnder(Block origin) {
        Block below = origin.getRelative(BlockFace.DOWN);
        if (below.isEmpty()) {
            below = below.getRelative(BlockFace.DOWN);
        }
        return below.isEmpty() ? Optional.empty() : Optional.of(below);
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
