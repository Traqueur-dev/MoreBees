package fr.traqueur.morebees.api.events;

import fr.traqueur.morebees.api.models.BeeType;
import fr.traqueur.morebees.api.models.Tool;
import org.bukkit.entity.Bee;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.jetbrains.annotations.NotNull;

/**
 * Called when a player is about to catch a bee with a bee jar or a bee box.
 * When it is cancelled, the bee stays in the world and the tool does not change.
 */
public class BeeCatchEvent extends PlayerEvent implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Bee bee;
    private final BeeType beeType;
    private final Tool tool;
    private boolean cancelled;

    /**
     * Creates the event.
     *
     * @param player  the player
     * @param bee     the bee
     * @param beeType the type of the bee
     * @param tool    the kind of tool
     */
    public BeeCatchEvent(@NotNull Player player, @NotNull Bee bee, @NotNull BeeType beeType, @NotNull Tool tool) {
        super(player);
        this.bee = bee;
        this.beeType = beeType;
        this.tool = tool;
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
     * Gets the bee to catch.
     *
     * @return the bee
     */
    public @NotNull Bee getBee() {
        return this.bee;
    }

    /**
     * Gets the type of the bee.
     *
     * @return the type of the bee
     */
    public @NotNull BeeType getBeeType() {
        return this.beeType;
    }

    /**
     * Gets the tool in the hand of the player.
     *
     * @return the kind of tool
     */
    public @NotNull Tool getTool() {
        return this.tool;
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
