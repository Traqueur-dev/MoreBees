package fr.traqueur.morebees.api.events;

import fr.traqueur.morebees.api.models.Mutation;
import org.bukkit.block.Block;
import org.bukkit.entity.Bee;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.entity.EntityEvent;
import org.jetbrains.annotations.NotNull;

/**
 * Called before a mutation removes the block under a bee.
 * When it is cancelled, the block and the nectar stay, no egg is dropped, and the bee tries again a few seconds later.
 */
public class BeeMutateEvent extends EntityEvent implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Mutation mutation;
    private final Block block;
    private boolean cancelled;

    /**
     * Creates the event.
     *
     * @param bee      the bee
     * @param mutation the mutation about to happen
     * @param block    the block under the bee
     */
    public BeeMutateEvent(@NotNull Bee bee, @NotNull Mutation mutation, @NotNull Block block) {
        super(bee);
        this.mutation = mutation;
        this.block = block;
    }

    /**
     * Gets the listeners of this event, as Bukkit asks for.
     *
     * @return the listeners
     */
    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }

    @Override
    public @NotNull Bee getEntity() {
        return (Bee) this.entity;
    }

    /**
     * Gets the mutation about to happen.
     *
     * @return the mutation
     */
    public @NotNull Mutation getMutation() {
        return this.mutation;
    }

    /**
     * Gets the block that will be removed.
     *
     * @return the block
     */
    public @NotNull Block getBlock() {
        return this.block;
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
