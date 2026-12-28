package fr.traqueur.morebees.listeners;

import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.managers.BeeManager;
import fr.traqueur.morebees.api.models.BeeType;
import fr.traqueur.morebees.api.serialization.Keys;
import fr.traqueur.morebees.api.settings.BreedSettings;
import fr.traqueur.morebees.api.util.Util;
import io.papermc.paper.event.entity.EntityMoveEvent;
import io.papermc.paper.event.player.PlayerNameEntityEvent;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.entity.Bee;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityBreedEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.Optional;

public class BeeListener implements Listener {

    private final BeePlugin plugin;

    public BeeListener(BeePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteract(PlayerInteractEvent event) {
        if (event.useInteractedBlock() == Event.Result.DENY || event.useItemInHand() == Event.Result.DENY) {
            return;
        }
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        Block clickedBlock = event.getClickedBlock();
        if (clickedBlock == null) {
            return;
        }
        ItemStack item = event.getItem();
        if (item == null) {
            return;
        }

        Block spawnBlock = clickedBlock.getRelative(event.getBlockFace());
        Location spawnLocation = spawnBlock.getLocation().add(0.5, 0, 0.5);

        this.handleSpawn(event, event.getPlayer(), item, spawnLocation, false);
    }

    // Runs after ToolsListener, which must see the click before it is cancelled here
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInteract(PlayerInteractEntityEvent event) {
        if(!(event.getRightClicked() instanceof Bee bee)) {
            return;
        }
        boolean mainHand = event.getHand() == EquipmentSlot.HAND;
        Player player = event.getPlayer();
        ItemStack item = player.getInventory().getItem(event.getHand());
        BeeManager beeManager = plugin.getManager(BeeManager.class);
        if (mainHand && beeManager.getBeeTypeFromEgg(item).isPresent()) {
            this.handleSpawn(event, player, item, bee.getLocation(), true);
            return;
        }

        // The server unleashes a bee before it looks at the item
        if (bee.isLeashed() && player.equals(bee.getLeashHolder())) {
            return;
        }

        beeManager.getBeeTypeFromEntity(bee).ifPresent(beeType -> {
            if (!beeType.isFood(item)) {
                // Without this the server would feed the bee with any flower
                if (Tag.ITEMS_BEE_FOOD.isTagged(item.getType())) {
                    event.setCancelled(true);
                }
                return;
            }
            // Food in the off hand is left to the server
            if (!mainHand) {
                return;
            }
            event.setCancelled(true);
            if (!beeManager.canFeed(bee)) {
                return;
            }
            if (player.getGameMode() != GameMode.CREATIVE) {
                item.setAmount(item.getAmount() - 1);
            }
            beeManager.feed(player, bee);
        });
    }

    // The plugin makes its own name always visible, a name tag does not
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onNameTag(PlayerNameEntityEvent event) {
        if (event.getEntity() instanceof Bee bee
                && Keys.BEE_NAME.get(bee.getPersistentDataContainer(), PersistentDataType.STRING).isPresent()) {
            bee.setCustomNameVisible(false);
        }
    }

    private void handleSpawn(Cancellable event, Player player, ItemStack item, Location spawnLocation, boolean baby) {
        BeeManager beeManager = plugin.getManager(BeeManager.class);
        Optional<BeeType> beeType = beeManager.getBeeTypeFromEgg(item);

        if (beeType.isPresent()) {
            event.setCancelled(true);
            boolean spawned = beeManager.spawnBee(spawnLocation, beeType.get(), CreatureSpawnEvent.SpawnReason.SPAWNER_EGG, baby, false);

            if (spawned && player.getGameMode() != GameMode.CREATIVE) {
                item.setAmount(item.getAmount() - 1);
            }
        }
    }

    @EventHandler
    public void onBeesLoad(EntitiesLoadEvent event) {
        BeeManager beeManager = plugin.getManager(BeeManager.class);
        event.getEntities().stream()
            .filter(entity -> entity.getType() == EntityType.BEE)
            .map(entity -> (Bee) entity)
            .forEach(bee -> {
                beeManager.getBeeTypeFromEntity(bee).ifPresent(beeType -> {
                    beeManager.patchBee(bee, beeType);
                });
            });
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent event) {
        Entity entity = event.getEntity();
        if(entity.getType() != EntityType.BEE) {
            return;
        }
        if(!(entity instanceof Bee bee)) {
            return;
        }

        BeeManager beeManager = plugin.getManager(BeeManager.class);
        beeManager.getBeeTypeFromEntity(bee).ifPresent(beeType -> {
            beeManager.patchBee(bee, beeType);
        });
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBreed(EntityBreedEvent event) {
        BeeManager beeManager = plugin.getManager(BeeManager.class);
        Optional<BeeType> motherType = beeManager.getBeeTypeFromEntity(event.getMother());
        Optional<BeeType> fatherType = beeManager.getBeeTypeFromEntity(event.getFather());

        if(!(event.getEntity() instanceof Bee bee)) {
            return;
        }

        Util.ifBothPresent(motherType, fatherType, (mother, father) -> {
            BeeType child = beeManager.computeChildType(mother, father);
            beeManager.patchBee(bee, child);
        });
    }


    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onMove(EntityMoveEvent event) {
        if(!(event.getEntity() instanceof Bee bee)) {
            return;
        }

        if(!bee.hasNectar()) {
            return;
        }

        Location to = event.getTo().clone().subtract(0,1,0);
        if(to.getBlock().isEmpty()) {
            return;
        }
        BeeManager beeManager = this.plugin.getManager(BeeManager.class);
        beeManager.getBeeTypeFromEntity(bee).
                flatMap(beeType -> this.plugin.getSettings(BreedSettings.class).getMutation(beeType, to.getBlock()))
                .ifPresent(mutation -> {
                    beeManager.mutate(bee, mutation, to);
                });
    }

}
