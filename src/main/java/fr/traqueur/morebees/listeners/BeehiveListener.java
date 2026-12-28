package fr.traqueur.morebees.listeners;

import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.events.BeehiveHarvestEvent;
import fr.traqueur.morebees.api.managers.BeeManager;
import fr.traqueur.morebees.api.managers.BeehiveManager;
import fr.traqueur.morebees.api.managers.ToolsManager;
import fr.traqueur.morebees.api.managers.UpgradesManager;
import fr.traqueur.morebees.api.models.BeeType;
import fr.traqueur.morebees.api.models.Upgrade;
import fr.traqueur.morebees.api.util.Util;
import fr.traqueur.morebees.hooks.Hooks;
import fr.traqueur.morebees.hooks.jobs.JobsHook;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Beehive;
import org.bukkit.block.Block;
import org.bukkit.block.data.Directional;
import org.bukkit.entity.Bee;
import org.bukkit.entity.Item;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockDispenseEvent;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;

import java.util.Map;
import java.util.UUID;

public class BeehiveListener implements Listener {

    private final BeePlugin plugin;
    // The hive a dispenser is shearing, to remove the vanilla combs
    private Block shearedHive;

    public BeehiveListener(BeePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDrop(BlockDropItemEvent event) {
        BeehiveManager beehiveManager = this.plugin.getManager(BeehiveManager.class);
        beehiveManager.getBeehiveFromBlock(event.getBlockState()).ifPresent(beehive -> {
            // Without anything to keep, the item stays a vanilla one and stacks with the others
            if (beehive.getUpgrade().equals(Upgrade.NONE) && beehive.getHoneyCombCounts().isEmpty()) {
                return;
            }
            boolean hiveDropped = false;
            for (Item item : event.getItems()) {
                ItemStack itemStack = item.getItemStack();
                if(itemStack.getItemMeta() instanceof BlockStateMeta blockStateMeta && blockStateMeta.getBlockState() instanceof Beehive) {
                    item.setItemStack(beehive.patch(itemStack));
                    hiveDropped = true;
                    this.plugin.getSLF4JLogger().debug("Dropped beehive at {}", item.getLocation());
                }
            }
            // A nest broken without Silk Touch drops nothing that can keep the upgrade
            if (!hiveDropped && !beehive.getUpgrade().equals(Upgrade.NONE) && event.getPlayer().getGameMode() != GameMode.CREATIVE) {
                Block block = event.getBlock();
                block.getWorld().dropItemNaturally(block.getLocation(), beehive.getUpgrade().build());
            }
        });
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        // The server also undoes a placement it cannot build, without cancelling the event
        if (!event.canBuild()) {
            return;
        }

        BeehiveManager beehiveManager = this.plugin.getManager(BeehiveManager.class);
        UpgradesManager upgradesManager = this.plugin.getManager(UpgradesManager.class);
        ItemStack itemInHand = event.getItemInHand();

        Block block = event.getBlockPlaced();

        beehiveManager.getBeehiveFromItem(itemInHand).ifPresent(beehive -> {
            beehiveManager.saveBeehiveToBlock(block, beehive);

            ItemDisplay display = upgradesManager.createUpgradeDisplay(block, beehive.getUpgrade());
            UUID displayUUID = display == null ? null : display.getUniqueId();
            beehiveManager.editBeehive(block, beehiveToEdit -> {
                beehiveToEdit.setUpgradeId(displayUUID);
            });

            this.plugin.getSLF4JLogger().debug("Placed beehive at {}", block.getLocation());
        });
    }


    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityChangeBlockEvent(EntityChangeBlockEvent event) {
        BeeManager beeManager = this.plugin.getManager(BeeManager.class);
        BeehiveManager beehiveManager = this.plugin.getManager(BeehiveManager.class);

        if(!(event.getEntity() instanceof Bee bee)) {
            return;
        }

        if(!(event.getBlock().getState() instanceof org.bukkit.block.Beehive beehiveState)) {
            return;
        }

        if(!(beehiveState.getBlockData() instanceof org.bukkit.block.data.type.Beehive beehiveData)) {
            return;
        }

        if(beehiveData.getHoneyLevel() > beehiveData.getMaximumHoneyLevel()) {
            return;
        }

        Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
            Util.ifBothPresent(beehiveManager.getBeehiveFromBlock(event.getBlock().getState()), beeManager.getBeeTypeFromEntity(bee), (beehive, beeType) -> {
                beehive.addHoney(beeType, 1);
                this.plugin.getSLF4JLogger().debug("Bee {} added {} honey to beehive at {}", bee.getUniqueId(), beeType.displayName(), event.getBlock().getLocation());
                beehiveManager.saveBeehiveToBlock(event.getBlock(), beehive);
            });
        }, 1L);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerInteractEvent(PlayerInteractEvent event) {
        if(event.useInteractedBlock() == Event.Result.DENY || event.useItemInHand() == Event.Result.DENY) return;
        if(event.getClickedBlock() == null) return;
        if(event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        ItemStack item = event.getItem();
        if(item == null || item.getType() != Material.SHEARS) return;
        // A tool made of shears does not harvest
        if(this.plugin.getManager(ToolsManager.class).getTool(item).isPresent()) return;

        Block block = event.getClickedBlock();
        if(!(block.getBlockData() instanceof org.bukkit.block.data.type.Beehive beehiveData) || !this.isFull(block)) {
            return;
        }

        event.setUseInteractedBlock(Event.Result.DENY);

        if(!this.harvest(block, event.getPlayer(), event.getPlayer().getLocation())) {
            return;
        }

        // Change the block data only: updating a state read before the harvest would write the old counts back
        beehiveData.setHoneyLevel(0);
        block.setBlockData(beehiveData);
    }

    // The server harvests the hive itself with a bottle: only the stored combs are left to empty
    @EventHandler(priority = EventPriority.MONITOR)
    public void onBottleHarvest(PlayerInteractEvent event) {
        if(event.useInteractedBlock() == Event.Result.DENY || event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        ItemStack item = event.getItem();
        if(item == null || item.getType() != Material.GLASS_BOTTLE) return;
        // As the server does: a spectator or a sneaking player does not use the block with an item
        Player player = event.getPlayer();
        if(player.getGameMode() == GameMode.SPECTATOR || player.isSneaking()) return;
        if(!this.isFull(event.getClickedBlock())) return;

        this.plugin.getManager(BeehiveManager.class)
                .editBeehive(event.getClickedBlock(), fr.traqueur.morebees.api.models.Beehive::takeKnownHoney);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDispenserHarvest(BlockDispenseEvent event) {
        Block dispenser = event.getBlock();
        Material item = event.getItem().getType();
        // A dropper only drops the item
        if(dispenser.getType() != Material.DISPENSER || (item != Material.GLASS_BOTTLE && item != Material.SHEARS)) {
            return;
        }

        Block hive = dispenser.getRelative(((Directional) dispenser.getBlockData()).getFacing());
        if(!this.isFull(hive)) {
            return;
        }

        if(item == Material.GLASS_BOTTLE) {
            this.plugin.getManager(BeehiveManager.class)
                    .editBeehive(hive, fr.traqueur.morebees.api.models.Beehive::takeKnownHoney);
        } else if(!this.harvest(hive, null, hive.getLocation())) {
            // Refused by a plugin: the dispenser must not shear the hive either
            event.setCancelled(true);
        } else {
            // The server drops its own combs right after this event
            this.shearedHive = hive;
            Bukkit.getScheduler().runTask(this.plugin, () -> this.shearedHive = null);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onVanillaCombs(ItemSpawnEvent event) {
        if(this.shearedHive != null && event.getEntity().getItemStack().getType() == Material.HONEYCOMB
                && event.getLocation().getBlock().equals(this.shearedHive)) {
            event.setCancelled(true);
            this.shearedHive = null;
        }
    }

    private boolean isFull(Block block) {
        return block.getBlockData() instanceof org.bukkit.block.data.type.Beehive data
                && data.getHoneyLevel() >= data.getMaximumHoneyLevel();
    }

    /**
     * Empties the stored honeycombs and drops them. The player is null when a dispenser harvests.
     *
     * @return false if a plugin refused the harvest, and nothing changed
     */
    private boolean harvest(Block block, Player player, Location location) {
        BeehiveManager beehiveManager = this.plugin.getManager(BeehiveManager.class);
        fr.traqueur.morebees.api.models.Beehive beehive = beehiveManager.getBeehiveFromBlock(block.getState()).orElse(null);
        if(beehive == null) {
            return true;
        }

        // The multiplier only applies to the drop, the hive loses what it had stored
        Map<BeeType, Integer> drops = beehive.takeKnownHoney();
        drops.replaceAll((beeType, count) -> beehive.getUpgrade().dropAmount(count));

        BeehiveHarvestEvent event = new BeehiveHarvestEvent(block, player, beehive.getUpgrade().produceBlocks(), drops);
        if(!event.callEvent()) {
            return false;
        }

        beehiveManager.editBeehive(block, fr.traqueur.morebees.api.models.Beehive::takeKnownHoney);
        this.dropCombs(event, location);
        return true;
    }

    private void dropCombs(BeehiveHarvestEvent event, Location location) {
        Player player = event.getPlayer();
        Block block = event.getBlock();
        boolean produceBlocks = event.isProducingBlocks();
        event.getDrops().forEach((beeType, realAmount) -> {
            if(realAmount <= 0) {
                return;
            }
            ItemStack template = beeType.honey(1, produceBlocks);
            if(player != null) {
                final int amountForJobs = realAmount * (produceBlocks ? 4 : 1);
                Hooks.JOBS.<JobsHook>get().ifPresent(hook -> {
                    hook.collectHoneycomb(player, block, beeType, amountForJobs);
                });
            }
            this.plugin.getSLF4JLogger().debug("Dropping honey combs{} for bee type {}: {}",produceBlocks ? " blocks" : "", beeType.type(), realAmount);
            this.dropHoney(location, realAmount, template);
        });
    }

    private void dropHoney(Location location, int amount, ItemStack template) {
        while(amount > 0) {
            int toRemove = Math.min(amount, template.getMaxStackSize());
            ItemStack honeyComb = template.clone();
            honeyComb.setAmount(toRemove);
            location.getWorld().dropItemNaturally(location, honeyComb);
            amount -= toRemove;
        }
    }


}
