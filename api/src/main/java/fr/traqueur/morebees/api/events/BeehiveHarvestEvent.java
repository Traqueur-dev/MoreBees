package fr.traqueur.morebees.api.events;

import fr.traqueur.morebees.api.models.BeeType;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.block.BlockEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Called when a player or a dispenser shears a full hive, before the honeycombs are dropped.
 * When it is cancelled, the hive keeps its honey and its honeycombs.
 * It is not called for a bottle, which gives no honeycomb.
 */
public class BeehiveHarvestEvent extends BlockEvent implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final boolean blocks;
    private final Map<BeeType, Integer> drops;
    private boolean cancelled;

    /**
     * Creates the event.
     *
     * @param hive   the block of the hive
     * @param player the player, or null for a dispenser
     * @param blocks whether the hive gives honey blocks
     * @param drops  the amount for each bee type
     */
    public BeehiveHarvestEvent(@NotNull Block hive, @Nullable Player player, boolean blocks, @NotNull Map<BeeType, Integer> drops) {
        super(hive);
        this.player = player;
        this.blocks = blocks;
        this.drops = new HashMap<>(drops);
    }

    /**
     * Gets the listeners of this event, as Bukkit asks for.
     *
     * @return the listeners
     */
    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }

    /**
     * Gets the player who shears the hive, or null for a dispenser.
     *
     * @return the player, or null for a dispenser
     */
    public @Nullable Player getPlayer() {
        return this.player;
    }

    /**
     * Tells whether the upgrade of the hive turns the honeycombs into honey blocks.
     *
     * @return true for honey blocks, false for honeycombs
     */
    public boolean isProducingBlocks() {
        return this.blocks;
    }

    /**
     * Gets how many honeycombs, or honey blocks, drop for each bee type. The multiplier of the upgrade is already applied.
     * Change this map to change what drops: the player is also paid for the new amounts with Jobs.
     *
     * @return a map that can be changed
     */
    public @NotNull Map<BeeType, Integer> getDrops() {
        return this.drops;
    }

    @Override
    public boolean isCancelled() {
        return this.cancelled;
    }

    @Override
    public void setCancelled(boolean cancel) {
        this.cancelled = cancel;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }
}
