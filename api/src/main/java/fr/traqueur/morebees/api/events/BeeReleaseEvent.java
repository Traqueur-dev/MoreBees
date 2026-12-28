package fr.traqueur.morebees.api.events;

import fr.traqueur.morebees.api.models.BeeData;
import fr.traqueur.morebees.api.models.Tool;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.jetbrains.annotations.NotNull;

/**
 * Called when a player is about to release a bee from a bee jar or a bee box, once for each bee.
 * When it is cancelled, this bee and the ones still in the tool stay there.
 */
public class BeeReleaseEvent extends PlayerEvent implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private final BeeData bee;
    private final Tool tool;
    private final Location location;
    private boolean cancelled;

    /**
     * Creates the event.
     *
     * @param player   the player
     * @param bee      what the tool kept of the bee
     * @param tool     the kind of tool
     * @param location where the bee is going to be
     */
    public BeeReleaseEvent(@NotNull Player player, @NotNull BeeData bee, @NotNull Tool tool, @NotNull Location location) {
        super(player);
        this.bee = bee;
        this.tool = tool;
        this.location = location;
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
     * Gets the bee to release: its type, its age and its nectar.
     *
     * @return what the tool kept of the bee
     */
    public @NotNull BeeData getBee() {
        return this.bee;
    }

    /**
     * Gets the tool in the hand of the player.
     *
     * @return the kind of tool
     */
    public @NotNull Tool getTool() {
        return this.tool;
    }

    /**
     * Gets where the bee is going to appear.
     *
     * @return a copy of the location
     */
    public @NotNull Location getLocation() {
        return this.location.clone();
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
