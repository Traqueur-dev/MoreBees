package fr.traqueur.morebees.listeners;

import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.Messages;
import fr.traqueur.morebees.api.managers.BeeManager;
import fr.traqueur.morebees.api.managers.ToolsManager;
import fr.traqueur.morebees.api.models.BeeData;
import fr.traqueur.morebees.api.models.Tool;
import fr.traqueur.morebees.api.util.Formatter;
import fr.traqueur.morebees.api.util.MiniMessageHelper;
import fr.traqueur.morebees.api.util.Util;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Bee;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.*;

public class ToolsListener implements Listener {

    private final BeePlugin plugin;
    private final Set<UUID> catchers;

    public ToolsListener(BeePlugin plugin) {
        this.plugin = plugin;
        this.catchers = new HashSet<>();
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }

        // The block of a click in the air is always denied, so it only counts when there is one
        boolean blockDenied = event.getClickedBlock() != null && event.useInteractedBlock() == Event.Result.DENY;
        if (blockDenied || event.useItemInHand() == Event.Result.DENY) {
            return;
        }

        if(this.catchers.contains(event.getPlayer().getUniqueId())) {
            return;
        }

        if(!event.getAction().isRightClick()) {
            return;
        }

        Location location = event.getClickedBlock() != null ? event.getClickedBlock().getLocation() : event.getPlayer().getLocation();
        if (event.getClickedBlock() != null) {
            location = location.add(event.getBlockFace().getDirection());
        }
        location = location.add(0.5, 0, 0.5);

        Location finalLocation = location;
        ItemStack toolItem = event.getPlayer().getInventory().getItemInMainHand();
        ToolsManager toolsManager = plugin.getManager(ToolsManager.class);
        BeeManager beeManager = plugin.getManager(BeeManager.class);

        toolsManager.getTool(toolItem).ifPresent(tool -> {
            ItemStack single = singleTool(toolItem);
            boolean released = false;
            do {
                // The tool only changes once the bee is in the world, so a refused spawn does not lose it
                ItemStack afterRelease = single.clone();
                List<BeeData> bees = toolsManager.releaseBee(afterRelease, false);
                if (bees.isEmpty()) {
                    break;
                }
                BeeData beeData = bees.getFirst();
                if (!beeManager.spawnBee(finalLocation, beeData.type(), CreatureSpawnEvent.SpawnReason.CUSTOM, !beeData.isAdult(), beeData.hasNectar())) {
                    break;
                }
                single.setItemMeta(afterRelease.getItemMeta());
                released = true;
                this.plugin.getSLF4JLogger().debug("Released bee of type {} with tool {} at location {}",
                        beeData.type().type(),
                        tool.name(),
                        finalLocation);
            } while (event.getPlayer().isSneaking());

            if (released) {
                this.takeFromStack(event.getPlayer(), toolItem, single);
            }
        });

    }

    // Runs before BeeListener, which cancels every click on a bee
    @EventHandler(priority = EventPriority.HIGH)
    public void onEntityInteract(PlayerInteractEntityEvent event) {
        BeeManager beeManager = plugin.getManager(BeeManager.class);
        ToolsManager toolsManager = plugin.getManager(ToolsManager.class);

        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }

        ItemStack toolItem = event.getPlayer().getInventory().getItemInMainHand();
        Optional<Tool> toolOpt = toolsManager.getTool(toolItem);
         if (toolOpt.isEmpty()) {
             return;
        }

        // The client still sends a click in the air after a denied click on an entity, it must not release a bee
        if (event.isCancelled()) {
            this.ignoreNextClick(event.getPlayer());
            return;
        }

        if(!(event.getRightClicked() instanceof Bee bee)) {
            return;
        }

        if(toolsManager.isFull(toolItem)) {
            Messages.TOOL_FULL.send(event.getPlayer(), Formatter.format("tool", MiniMessageHelper.unparse(toolItem.getItemMeta().itemName())));
            return;
        }

        Util.ifBothPresent(beeManager.getBeeTypeFromEntity(bee), toolOpt, (beeType, tool) -> {
            ItemStack single = singleTool(toolItem);
            toolsManager.catchBee(single, bee, beeType);
            this.takeFromStack(event.getPlayer(), toolItem, single);
            this.ignoreNextClick(event.getPlayer());
            event.setCancelled(true);
            this.plugin.getSLF4JLogger().debug("Caught bee {} of type {} with tool {}",
                    bee.getUniqueId(),
                    beeType.type(),
                    tool.name());
        });
    }

    /**
     * Ignores for a few ticks the click that follows one on an entity, so it does not release a bee.
     */
    private void ignoreNextClick(Player player) {
        this.catchers.add(player.getUniqueId());
        Bukkit.getScheduler().runTaskLater(this.plugin, () -> this.catchers.remove(player.getUniqueId()), 5L);
    }

    /**
     * Gets the tool to work on: the held item itself, or a copy of one tool when the player holds a stack.
     */
    private ItemStack singleTool(ItemStack held) {
        return held.getAmount() > 1 ? held.asOne() : held;
    }

    /**
     * Moves a tool that was split from the held stack to the inventory, once its content has changed.
     */
    private void takeFromStack(Player player, ItemStack held, ItemStack single) {
        if (single != held) {
            held.subtract();
            Util.giveItem(player, single);
        }
    }

}
