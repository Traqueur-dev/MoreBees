package fr.traqueur.morebees.listeners;

import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.managers.BeeManager;
import fr.traqueur.morebees.api.managers.BeehiveManager;
import fr.traqueur.morebees.api.managers.UpgradesManager;
import fr.traqueur.morebees.api.models.BeeType;
import fr.traqueur.morebees.api.models.Upgrade;
import fr.traqueur.morebees.api.util.Util;
import fr.traqueur.morebees.hooks.Hooks;
import fr.traqueur.morebees.hooks.jobs.JobsHook;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Beehive;
import org.bukkit.block.Block;
import org.bukkit.entity.Bee;
import org.bukkit.entity.Item;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class BeehiveListener implements Listener {

    private final BeePlugin plugin;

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
            for (Item item : event.getItems()) {
                ItemStack itemStack = item.getItemStack();
                if(itemStack.getItemMeta() instanceof BlockStateMeta blockStateMeta && blockStateMeta.getBlockState() instanceof Beehive) {
                    item.setItemStack(beehive.patch(itemStack));
                    this.plugin.getSLF4JLogger().debug("Dropped beehive at {}", item.getLocation());
                }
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
        if(event.getHand() != EquipmentSlot.HAND) return;
        if(event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        if(event.getPlayer().getInventory().getItemInMainHand().getType() != Material.SHEARS) return;
        if(!(event.getClickedBlock().getState() instanceof org.bukkit.block.Beehive)) return;
        if(!(event.getClickedBlock().getBlockData() instanceof org.bukkit.block.data.type.Beehive beehiveData)) return;

        if(beehiveData.getHoneyLevel() < beehiveData.getMaximumHoneyLevel()) {
            return;
        }

        BeehiveManager beehiveManager = this.plugin.getManager(BeehiveManager.class);

        event.setUseInteractedBlock(Event.Result.DENY);

        beehiveManager.editBeehive(event.getClickedBlock(), beehive -> {
            Map<BeeType, Integer> honeyCombCounts = new HashMap<>(beehive.getHoneyCombCounts());
            for (Map.Entry<BeeType, Integer> beeTypeIntegerEntry : honeyCombCounts.entrySet()) {
                BeeType beeType = beeTypeIntegerEntry.getKey();
                if (beeType.isUnknown()) {
                    continue; // Its item cannot be built: the honey stays in the hive
                }
                int count = beeTypeIntegerEntry.getValue();
                this.collectForType(beeType, count, beehive, event.getClickedBlock(), event.getPlayer());
            }
        });

        // Change the block data only: updating a state read before the harvest would write the old counts back
        beehiveData.setHoneyLevel(0);
        event.getClickedBlock().setBlockData(beehiveData);
    }

    private void collectForType(BeeType beeType, int count, fr.traqueur.morebees.api.models.Beehive beehive, Block  block, Player player) {
        ItemStack template = beeType.honey(1, beehive.getUpgrade().produceBlocks());
        int realAmount = beehive.getUpgrade().dropAmount(count);
        final int amountForJobs = realAmount * (beehive.getUpgrade().produceBlocks() ?  4 : 1);
        Hooks.JOBS.<JobsHook>get().ifPresent(hook -> {
            hook.collectHoneycomb(player, block, beeType, amountForJobs);
        });
        this.plugin.getSLF4JLogger().debug("Dropping honey combs{} for bee type {}: {}",beehive.getUpgrade().produceBlocks() ? " blocks" : "", beeType.type(), realAmount);
        // The multiplier only applies to the drop, the hive loses what it had stored
        beehive.removeHoney(beeType, count);
        this.dropHoney(player, realAmount, template);
    }

    private void dropHoney(Player player, int amount, ItemStack template) {
        while(amount > 0) {
            int toRemove = Math.min(amount, template.getMaxStackSize());
            ItemStack honeyComb = template.clone();
            honeyComb.setAmount(toRemove);
            player.getWorld().dropItemNaturally(player.getLocation(), honeyComb);
            amount -= toRemove;
        }
    }


}
