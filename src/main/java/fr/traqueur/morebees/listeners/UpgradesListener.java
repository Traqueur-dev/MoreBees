package fr.traqueur.morebees.listeners;

import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.managers.BeehiveManager;
import fr.traqueur.morebees.api.managers.UpgradesManager;
import fr.traqueur.morebees.api.models.Beehive;
import fr.traqueur.morebees.api.models.Upgrade;
import fr.traqueur.morebees.api.util.Util;
import org.bukkit.ExplosionResult;
import org.bukkit.GameMode;
import org.bukkit.block.Block;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class UpgradesListener implements Listener {

    private final BeePlugin plugin;

    public UpgradesListener(BeePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteract(PlayerInteractEvent event) {
        if (event.useInteractedBlock() == Event.Result.DENY) return;
        UpgradesManager upgradesManager = this.plugin.getManager(UpgradesManager.class);
        BeehiveManager beehiveManager = this.plugin.getManager(BeehiveManager.class);
        if(event.getHand() != EquipmentSlot.HAND) return;
        if(event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        Block clickedBlock = event.getClickedBlock();
        if (clickedBlock == null) return;

        if(!(clickedBlock.getState() instanceof org.bukkit.block.Beehive beehiveState)) {
            return; // Not a beehive block
        }
        if(!(beehiveState.getBlockData() instanceof org.bukkit.block.data.type.Beehive beehiveData)) {
            return; // Not a beehive block
        }

        if (!beehiveData.getFacing().equals(event.getBlockFace())) {
            return; // Not facing the beehive
        }

        Optional<Beehive> beehiveOptional = beehiveManager.getBeehiveFromBlock(clickedBlock.getState());
        if (beehiveOptional.isEmpty()) return;
        Beehive beehive = beehiveOptional.get();

        Upgrade upgrade = beehive.getUpgrade();
        UUID currentDisplayUUID = beehive.getUpgradeId();

        if(player.isSneaking() && !upgrade.equals(Upgrade.NONE)) {
            event.setCancelled(true);
            if (upgrade.isUnknown()) {
                this.warnLocked(upgrade, clickedBlock);
                return;
            }
            //only remove upgrade if player is sneaking
            ItemStack toGive = upgrade.build();
            Util.giveItem(player, toGive);
            beehiveManager.editBeehive(event.getClickedBlock(), beehiveToEdit -> {
                beehiveToEdit.setUpgrade(Upgrade.NONE);
                beehiveToEdit.setUpgradeId(null);
            });

            upgradesManager.removeUpgradeDisplay(currentDisplayUUID);

            this.plugin.getSLF4JLogger().debug("Removed upgrade {} from beehive at {}", upgrade.id(), clickedBlock.getLocation());
            return;
        }

        if (event.useItemInHand() == Event.Result.DENY) return;

        ItemStack upgradeItem = event.getItem();
        upgradesManager.getUpgradeFromItem(upgradeItem).ifPresent(toAdd -> {
            event.setCancelled(true);
            if(toAdd.id().equals(upgrade.id()) || toAdd.isUnknown()) {
                return;
            }
            if (upgrade.isUnknown()) {
                this.warnLocked(upgrade, clickedBlock);
                return;
            }

            if(!upgrade.equals(Upgrade.NONE)) {
                ItemStack toGive = upgrade.build();
                Util.giveItem(player, toGive);
            }

            if(player.getGameMode() != GameMode.CREATIVE && upgradeItem != null) {
                upgradeItem.setAmount(upgradeItem.getAmount() - 1);
            }

            ItemDisplay newDisplay = upgradesManager.createUpgradeDisplay(clickedBlock, toAdd);
            UUID newDisplayUUID = newDisplay == null ? null : newDisplay.getUniqueId();

            beehiveManager.editBeehive(event.getClickedBlock(), beehiveToEdit -> {
                beehiveToEdit.setUpgrade(toAdd);
                beehiveToEdit.setUpgradeId(newDisplayUUID);
            });

            upgradesManager.removeUpgradeDisplay(currentDisplayUUID);
            this.plugin.getSLF4JLogger().debug("Added upgrade {} to beehive at {}", toAdd.id(), clickedBlock.getLocation());
        });
    }

    private void warnLocked(Upgrade upgrade, Block block) {
        this.plugin.getSLF4JLogger().warn("The upgrade '{}' of the beehive at {} {} {} in {} cannot be removed or replaced: it is not in upgrades.yml",
                upgrade.id(), block.getX(), block.getY(), block.getZ(), block.getWorld().getName());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        UpgradesManager upgradesManager = this.plugin.getManager(UpgradesManager.class);
        BeehiveManager beehiveManager = this.plugin.getManager(BeehiveManager.class);
        Block block = event.getBlock();

        beehiveManager.getBeehiveFromBlock(block.getState()).ifPresent(beehive -> {
            UUID currentDisplayUUID = beehive.getUpgradeId();
            upgradesManager.removeUpgradeDisplay(currentDisplayUUID);
        });
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        this.dropUpgrades(event.getExplosionResult(), event.blockList());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        this.dropUpgrades(event.getExplosionResult(), event.blockList());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBurn(BlockBurnEvent event) {
        this.dropUpgrade(event.getBlock());
    }

    // Paper calls this right after ChunkLoadEvent, and also for chunks without any entity
    @EventHandler
    public void onEntitiesLoad(EntitiesLoadEvent event) {
        this.plugin.getManager(UpgradesManager.class).loadBeehives(event.getChunk());
    }

    private void dropUpgrades(ExplosionResult result, List<Block> blocks) {
        // The other results, like the one of wind charges, keep the listed blocks
        if (result != ExplosionResult.DESTROY && result != ExplosionResult.DESTROY_WITH_DECAY) {
            return;
        }
        blocks.forEach(this::dropUpgrade);
    }

    /**
     * Drops the upgrade of a beehive about to be destroyed: nothing the server drops for it keeps the upgrade.
     */
    private void dropUpgrade(Block block) {
        BeehiveManager beehiveManager = this.plugin.getManager(BeehiveManager.class);
        beehiveManager.getBeehiveFromBlock(block.getState())
                .filter(beehive -> !beehive.getUpgrade().equals(Upgrade.NONE))
                .ifPresent(beehive -> {
                    if (beehive.getUpgrade().isUnknown()) {
                        this.plugin.getManager(UpgradesManager.class).removeUpgradeDisplay(beehive.getUpgradeId());
                        this.plugin.getSLF4JLogger().warn("The upgrade '{}' of the beehive destroyed at {} {} {} in {} is lost: it is not in upgrades.yml, so its item cannot be built",
                                beehive.getUpgrade().id(), block.getX(), block.getY(), block.getZ(), block.getWorld().getName());
                        return;
                    }
                    ItemStack upgradeItem = beehive.getUpgrade().build();
                    this.plugin.getManager(UpgradesManager.class).removeUpgradeDisplay(beehive.getUpgradeId());
                    // Removed from the hive first, so that it cannot be given a second time
                    beehiveManager.editBeehive(block, beehiveToEdit -> {
                        beehiveToEdit.setUpgrade(Upgrade.NONE);
                        beehiveToEdit.setUpgradeId(null);
                    });
                    // Fire would otherwise burn the item right away
                    block.getWorld().dropItemNaturally(block.getLocation(), upgradeItem, item -> item.setInvulnerable(true));
                });
    }

}
