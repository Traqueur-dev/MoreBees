package fr.traqueur.morebees.managers;

import fr.traqueur.morebees.api.managers.BeehiveManager;
import fr.traqueur.morebees.api.managers.UpgradesManager;
import fr.traqueur.morebees.api.models.Upgrade;
import fr.traqueur.morebees.api.serialization.Keys;
import fr.traqueur.morebees.api.serialization.datas.UpgradeDataType;
import fr.traqueur.morebees.listeners.UpgradesListener;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.type.Beehive;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Stream;

public class UpgradesManagerImpl implements UpgradesManager {

    private static final float DISPLAY_SIZE = 0.3f; // Taille de l'item display (petit)
    private static final float OFFSET_FROM_FACE = 0.02f; // Distance de la face
    private static final float CORNER_OFFSET = 0.15f;

    private static final double SAME_POSITION = 0.0001;
    private static final float SAME_ANGLE = 0.01f;

    public UpgradesManagerImpl() {
        this.getPlugin().registerListener(new UpgradesListener(this.getPlugin()));

        Bukkit.getScheduler().runTask(this.getPlugin(), () -> this.loadBeehives());
    }

    @Override
    public void loadBeehives() {
        for (World world : Bukkit.getWorlds()) {
            for (Chunk loadedChunk : world.getLoadedChunks()) {
                this.loadBeehives(loadedChunk, block -> true);
            }
        }
    }

    @Override
    public void loadBeehives(Chunk chunk) {
        this.loadBeehives(chunk, block -> true);

        for (BlockFace side : new BlockFace[]{BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST}) {
            int x = chunk.getX() + side.getModX();
            int z = chunk.getZ() + side.getModZ();
            if (chunk.getWorld().isChunkLoaded(x, z)) {
                this.loadBeehives(chunk.getWorld().getChunkAt(x, z), block -> {
                    Location icon = this.calculateDisplayLocation(block);
                    return icon != null && icon.getBlockX() >> 4 == chunk.getX() && icon.getBlockZ() >> 4 == chunk.getZ();
                });
            }
        }
    }

    private void loadBeehives(Chunk chunk, Predicate<Block> filter) {
        chunk.getTileEntities(block -> Tag.BEEHIVES.isTagged(block.getType()) && filter.test(block), false).forEach(blockState -> {
            if (blockState instanceof org.bukkit.block.Beehive beehiveState) {
                Location center = beehiveState.getLocation().add(0.5, 0.5, 0.5);
                this.loadBeehive(beehiveState, center.getWorld().getNearbyEntities(center, 1, 1, 1).stream());
            }
        });
    }

    @Override
    public Optional<Upgrade> getUpgradeFromItem(ItemStack itemStack) {
        if (itemStack == null || itemStack.getType().isAir()) {
            return Optional.empty();
        }
        ItemMeta itemMeta = itemStack.getItemMeta();
        if (itemMeta == null) {
            return Optional.empty();
        }
        PersistentDataContainer persistentDataContainer = itemMeta.getPersistentDataContainer();
        return Keys.UPGRADE_ID.get(persistentDataContainer, UpgradeDataType.INSTANCE);
    }

    @Override
    public ItemDisplay createUpgradeDisplay(Block beehiveBlock, Upgrade upgrade) {
        if (upgrade.equals(Upgrade.NONE) || upgrade.isUnknown()) {
            return null;
        }

        Location displayLocation = calculateDisplayLocation(beehiveBlock);
        if (displayLocation == null) {
            return null;
        }

        ItemDisplay itemDisplay = displayLocation.getWorld().spawn(displayLocation, ItemDisplay.class);

        // Configuration de l'ItemDisplay
        ItemStack upgradeItem = upgrade.build();
        itemDisplay.setItemStack(upgradeItem);

        // Transformation pour la taille et la position
        Transformation transformation = new Transformation(
                new Vector3f(0, 0, 0), // Translation
                new AxisAngle4f(0, 0, 0, 1), // Rotation gauche
                new Vector3f(DISPLAY_SIZE, DISPLAY_SIZE, DISPLAY_SIZE), // Scale
                new AxisAngle4f(0, 0, 0, 1) // Rotation droite
        );
        itemDisplay.setTransformation(transformation);

        // Configuration additionnelle
        itemDisplay.setBillboard(ItemDisplay.Billboard.FIXED);
        itemDisplay.setViewRange(32.0f);
        itemDisplay.setPersistent(true);
        itemDisplay.setGlowing(false);

        return itemDisplay;
    }

    @Override
    public void removeUpgradeDisplay(UUID displayUUID) {
        if (displayUUID == null) return;

        if (Bukkit.getEntity(displayUUID) instanceof ItemDisplay display) {
            display.remove();
        }
    }

    @Override
    public void loadBeehive(org.bukkit.block.Beehive beehiveState, Stream<Entity> entities) {
        Block block = beehiveState.getBlock();
        Location location = this.calculateDisplayLocation(block);
        // The icon can be in the next chunk: until its entities are there, we cannot tell whether it exists
        if (location == null || !this.areEntitiesLoaded(location)) {
            return;
        }

        BeehiveManager beehiveManager = this.getPlugin().getManager(BeehiveManager.class);
        beehiveManager.getBeehiveFromBlock(beehiveState).ifPresent(beehive -> {
            List<ItemDisplay> icons = entities
                    .filter(entity -> entity instanceof ItemDisplay)
                    .map(entity -> (ItemDisplay) entity)
                    .filter(display -> display.getLocation().distanceSquared(location) < SAME_POSITION)
                    .filter(display -> this.getUpgradeFromItem(display.getItemStack()).isPresent())
                    .toList();

            Upgrade upgrade = beehive.getUpgrade();
            if (upgrade.equals(Upgrade.NONE)) {
                icons.forEach(Entity::remove);
                return;
            }

            // The upgrade was removed from the settings, put back or changed since the last save
            if (beehiveState.getMaxEntities() != upgrade.maxBees()) {
                beehiveManager.saveBeehiveToBlock(block, beehive);
            }
            if (upgrade.isUnknown()) {
                return;
            }

            UUID savedUUID = beehive.getUpgradeId();
            ItemDisplay icon = icons.stream()
                    .filter(display -> display.getUniqueId().equals(savedUUID))
                    .findFirst()
                    .or(() -> icons.stream().findFirst())
                    .orElseGet(() -> this.createUpgradeDisplay(block, upgrade));
            icons.stream().filter(display -> !display.equals(icon)).forEach(Entity::remove);
            this.refreshDisplay(icon, upgrade, location.getYaw());

            if (!icon.getUniqueId().equals(savedUUID)) {
                beehiveManager.editBeehive(block, beehiveToEdit -> beehiveToEdit.setUpgradeId(icon.getUniqueId()));
            }
        });
    }

    /**
     * Fixes an icon left by an older version: wrong orientation, or the item of a previous upgrade.
     */
    private void refreshDisplay(ItemDisplay icon, Upgrade upgrade, float yaw) {
        if (Math.abs(Math.IEEEremainder(icon.getLocation().getYaw() - yaw, 360)) > SAME_ANGLE) {
            icon.setRotation(yaw, 0);
        }
        boolean showsUpgrade = this.getUpgradeFromItem(icon.getItemStack())
                .filter(shown -> shown.id().equals(upgrade.id()))
                .isPresent();
        if (!showsUpgrade) {
            icon.setItemStack(upgrade.build());
        }
    }

    private boolean areEntitiesLoaded(Location location) {
        World world = location.getWorld();
        int x = location.getBlockX() >> 4;
        int z = location.getBlockZ() >> 4;
        return world.isChunkLoaded(x, z) && world.getChunkAt(x, z).isEntitiesLoaded();
    }

    private Location calculateDisplayLocation(Block beehiveBlock) {
        if (!(beehiveBlock.getBlockData() instanceof Beehive beehiveData)) {
            return null;
        }

        Location blockLocation = beehiveBlock.getLocation().add(0.5, 0.5, 0.5);
        // The client shows item displays turned by half a turn: look into the hive so that the icon faces outwards
        blockLocation.setDirection(beehiveData.getFacing().getOppositeFace().getDirection());

        // Calculer la position selon la direction de la ruche
        return switch (beehiveData.getFacing()) {
            case NORTH -> blockLocation.add(-CORNER_OFFSET, CORNER_OFFSET, -0.5 - OFFSET_FROM_FACE);
            case SOUTH -> blockLocation.add(CORNER_OFFSET, CORNER_OFFSET, 0.5 + OFFSET_FROM_FACE);
            case EAST -> blockLocation.add(0.5 + OFFSET_FROM_FACE, CORNER_OFFSET, -CORNER_OFFSET);
            case WEST -> blockLocation.add(-0.5 - OFFSET_FROM_FACE, CORNER_OFFSET, CORNER_OFFSET);
            default -> null;
        };
    }



}
