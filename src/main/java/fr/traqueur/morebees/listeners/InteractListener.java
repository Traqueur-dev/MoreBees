package fr.traqueur.morebees.listeners;

import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;

import java.util.HashMap;
import java.util.Map;

/**
 * Base of the listeners that react to {@link PlayerInteractEvent}.
 * <p>
 * Our listeners deny this event themselves and several of them can act on the same click, so the event is not
 * enough to know whether another plugin, such as a claim plugin, refused it. What was denied is read at
 * {@link EventPriority#HIGH}, before any of our listeners changes it, then the click is handled at
 * {@link EventPriority#HIGHEST}.
 * <p>
 * This class has to stay public: in a public subclass of a non public class, the compiler adds bridge methods
 * that hide the handlers below, and Bukkit does not register bridge methods.
 */
public abstract class InteractListener implements Listener {

    private final Map<PlayerInteractEvent, Denial> denials = new HashMap<>();

    @EventHandler(priority = EventPriority.HIGH)
    public void readDenial(PlayerInteractEvent event) {
        // A click in the air has no block to use, so only the item can be denied there
        boolean block = event.getClickedBlock() != null && event.useInteractedBlock() == Event.Result.DENY;
        boolean item = event.useItemInHand() == Event.Result.DENY;
        this.denials.put(event, new Denial(block, item));
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void dispatchInteract(PlayerInteractEvent event) {
        this.handleInteract(event, this.denials.remove(event));
    }

    protected abstract void handleInteract(PlayerInteractEvent event, Denial denial);

    /**
     * What other plugins denied on a click: the use of the clicked block and the use of the held item.
     */
    protected record Denial(boolean block, boolean item) {

        boolean any() {
            return this.block || this.item;
        }
    }

}
