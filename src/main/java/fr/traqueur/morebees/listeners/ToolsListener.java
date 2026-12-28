package fr.traqueur.morebees.listeners;

import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.Messages;
import fr.traqueur.morebees.api.events.BeeCatchEvent;
import fr.traqueur.morebees.api.events.BeeReleaseEvent;
import fr.traqueur.morebees.api.managers.BeeManager;
import fr.traqueur.morebees.api.managers.ToolsManager;
import fr.traqueur.morebees.api.models.BeeData;
import fr.traqueur.morebees.api.models.Tool;
import fr.traqueur.morebees.api.util.Formatter;
import fr.traqueur.morebees.api.util.MiniMessageHelper;
import fr.traqueur.morebees.api.util.Util;
import org.bukkit.Bukkit;
import org.bukkit.Fluid;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.data.Directional;
import org.bukkit.block.data.type.Beehive;
import org.bukkit.entity.Bee;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDispenseEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.*;

public class ToolsListener implements Listener {

    private final BeePlugin plugin;
    private final Set<UUID> catchers;
    private final Set<UUID> releasers;

    public ToolsListener(BeePlugin plugin) {
        this.plugin = plugin;
        this.catchers = new HashSet<>();
        this.releasers = new HashSet<>();
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteract(PlayerInteractEvent event) {
        if(!event.getAction().isRightClick()) {
            return;
        }

        // The client goes on with the off hand: the click that released a bee must do nothing else
        if (event.getHand() == EquipmentSlot.OFF_HAND && this.releasers.contains(event.getPlayer().getUniqueId())) {
            event.setCancelled(true);
            return;
        }

        ToolsManager toolsManager = plugin.getManager(ToolsManager.class);
        if (toolsManager.getTool(event.getItem()).isEmpty()) {
            return;
        }

        // The block of a click in the air is always denied, so it only counts when there is one
        boolean blockDenied = event.getClickedBlock() != null && event.useInteractedBlock() == Event.Result.DENY;
        boolean denied = blockDenied || event.useItemInHand() == Event.Result.DENY;
        this.denyVanillaUse(event);

        if (event.getHand() != EquipmentSlot.HAND || denied || this.catchers.contains(event.getPlayer().getUniqueId())) {
            return;
        }

        Location location = event.getClickedBlock() != null ? event.getClickedBlock().getLocation() : event.getPlayer().getLocation();
        if (event.getClickedBlock() != null) {
            location = location.add(event.getBlockFace().getDirection());
        }
        location = location.add(0.5, 0, 0.5);

        Location finalLocation = location;
        ItemStack toolItem = event.getPlayer().getInventory().getItemInMainHand();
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
                if (!new BeeReleaseEvent(event.getPlayer(), beeData, tool, finalLocation).callEvent()) {
                    break;
                }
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
                event.setCancelled(true);
                this.ignoreOffHand(event.getPlayer());
            }
        });

    }

    // A dispenser turns a bottle into a water or honey bottle. A dropper only moves it
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDispense(BlockDispenseEvent event) {
        Block dispenser = event.getBlock();
        if (dispenser.getType() != Material.DISPENSER
                || plugin.getManager(ToolsManager.class).getTool(event.getItem()).isEmpty()) {
            return;
        }

        Block front = dispenser.getRelative(((Directional) dispenser.getBlockData()).getFacing());
        boolean fullHive = front.getBlockData() instanceof Beehive hive && hive.getHoneyLevel() >= hive.getMaximumHoneyLevel();
        Fluid fluid = front.getWorld().getFluidData(front.getLocation()).getFluidType();
        if (fullHive || fluid == Fluid.WATER || fluid == Fluid.FLOWING_WATER) {
            event.setCancelled(true);
        }
    }

    /**
     * Keeps a click with a tool from using it as the vanilla item it is made of. The block still opens,
     * unless it takes the held item: then it would use the tool.
     */
    private void denyVanillaUse(PlayerInteractEvent event) {
        event.setUseItemInHand(Event.Result.DENY);
        Block block = event.getClickedBlock();
        if (block != null && this.takesHeldItem(block.getType())) {
            event.setUseInteractedBlock(Event.Result.DENY);
        }
    }

    private boolean takesHeldItem(Material block) {
        return Tag.BEEHIVES.isTagged(block) || Tag.CAULDRONS.isTagged(block) || block == Material.DECORATED_POT;
    }

    private void ignoreOffHand(Player player) {
        this.releasers.add(player.getUniqueId());
        Bukkit.getScheduler().runTaskLater(this.plugin, () -> this.releasers.remove(player.getUniqueId()), 2L);
    }

    // Runs before BeeListener, which handles food and spawn eggs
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
            if (!new BeeCatchEvent(event.getPlayer(), bee, beeType, tool).callEvent()) {
                this.ignoreNextClick(event.getPlayer());
                event.setCancelled(true);
                return;
            }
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
