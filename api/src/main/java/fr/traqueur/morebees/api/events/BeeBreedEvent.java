package fr.traqueur.morebees.api.events;

import fr.traqueur.morebees.api.models.BeeType;
import org.bukkit.entity.Bee;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.entity.EntityEvent;
import org.jetbrains.annotations.NotNull;

/**
 * Called when two bees have a child, once its type is chosen and before the child is in the world.
 * When it is cancelled, there is no child, as when {@link org.bukkit.event.entity.EntityBreedEvent} is cancelled.
 */
public class BeeBreedEvent extends EntityEvent implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Bee mother;
    private final Bee father;
    private BeeType childType;
    private boolean cancelled;

    /**
     * Creates the event.
     *
     * @param child     the child
     * @param mother    the mother
     * @param father    the father
     * @param childType the type chosen for the child
     */
    public BeeBreedEvent(@NotNull Bee child, @NotNull Bee mother, @NotNull Bee father, @NotNull BeeType childType) {
        super(child);
        this.mother = mother;
        this.father = father;
        this.childType = childType;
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
     * Gets the child. It does not have its type yet: use {@link #getChildType()}.
     *
     * @return the child
     */
    @Override
    public @NotNull Bee getEntity() {
        return (Bee) this.entity;
    }

    /**
     * Gets the mother.
     *
     * @return the mother
     */
    public @NotNull Bee getMother() {
        return this.mother;
    }

    /**
     * Gets the father.
     *
     * @return the father
     */
    public @NotNull Bee getFather() {
        return this.father;
    }

    /**
     * Gets the type the child is going to have.
     *
     * @return the type of the child
     */
    public @NotNull BeeType getChildType() {
        return this.childType;
    }

    /**
     * Changes the type of the child.
     *
     * @param childType the new type
     */
    public void setChildType(@NotNull BeeType childType) {
        this.childType = childType;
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
