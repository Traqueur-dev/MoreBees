package fr.traqueur.morebees.goals;

import com.destroystokyo.paper.entity.Pathfinder;
import com.destroystokyo.paper.entity.ai.Goal;
import com.destroystokyo.paper.entity.ai.GoalKey;
import com.destroystokyo.paper.entity.ai.GoalType;
import fr.traqueur.morebees.api.BeePlugin;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Bee;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;

public class BeePollinateGoal implements Goal<@NotNull Bee> {

    private static final SearchBox SEARCH_BOX = new SearchBox(10, 5);

    // The server runs the goals of a bee every 2 ticks (every 3 ticks when no player is near), so 10 passes are 1 second.
    // The delays are the ones of a vanilla bee.
    private static final int MIN_SEARCH_COOLDOWN = 10;
    private static final int MAX_SEARCH_COOLDOWN = 30;
    private static final int MAX_TRAVEL_PASSES = 300;

    // In server ticks: 30 seconds.
    private static final int UNREACHABLE_TICKS = 600;
    // Computing a path is expensive: the other flowers are tried at the next search.
    private static final int MAX_PATHS_PER_SEARCH = 5;
    private static final double POLLINATE_DISTANCE = 2.0;

    private final BeePlugin plugin;
    private final Bee bee;
    private final Predicate<Block> isFlower;
    // Flowers the bee could not reach, with the server tick from which it can try them again.
    private final Map<Block, Integer> unreachableFlowers;
    private Block targetFlower;

    private int travelPasses;
    private int pollinationTicks;
    private int searchCooldown;

    public BeePollinateGoal(BeePlugin plugin, Bee bee, Predicate<Block> isFlower) {
        this.bee = bee;
        this.isFlower = isFlower;
        this.plugin = plugin;
        this.unreachableFlowers = new HashMap<>();
        this.travelPasses = 0;
        this.pollinationTicks = 0;
        // Bees loaded together must not all search on the same tick.
        this.searchCooldown = ThreadLocalRandom.current().nextInt(MAX_SEARCH_COOLDOWN);
    }


    @Override
    public boolean shouldActivate() {
        if (bee.hasNectar() || bee.getAnger() > 0) {
            return false;
        }

        // Cooldown de recherche
        if (searchCooldown > 0) {
            searchCooldown--;
            return false;
        }

        targetFlower = findNearestFlower();
        if (targetFlower == null) {
            pauseSearch();
            return false;
        }
        return true;
    }


    @Override
    public boolean shouldStayActive() {
        if (targetFlower == null) return false;

        if (!isLoadedFlower(targetFlower)) return false;

        if (pollinationTicks > 0) {
            return true;
        }

        return !bee.hasNectar();
    }

    @Override
    public void start() {
        travelPasses = 0;
        pollinationTicks = 0;
    }

    @Override
    public void stop() {
        targetFlower = null;
        pollinationTicks = 0;
        pauseSearch();
    }

    @Override
    public void tick() {
        if (targetFlower == null) return;

        Location flowerLoc = targetFlower.getLocation().add(0.5, 0.5, 0.5);
        Location beeLoc = bee.getLocation();

        double distance = beeLoc.distance(flowerLoc);

        if (distance > POLLINATE_DISTANCE) {
            travelPasses++;
            if (travelPasses > MAX_TRAVEL_PASSES) {
                giveUpFlower();
                return;
            }
            moveToFlower(flowerLoc);
        } else {
            pollinateFlower();
        }
    }

    private void moveToFlower(Location flowerLoc) {
        Location beeLoc = bee.getLocation();
        Vector direction = flowerLoc.toVector().subtract(beeLoc.toVector()).normalize();
        Location target = flowerLoc.clone().add(direction.multiply(-0.5)).add(0, 0.5, 0);
        bee.getPathfinder().moveTo(target, 1.0);
    }

    private void pollinateFlower() {
        pollinationTicks++;

        float rotationSpeed = 90f;
        float currentBodyYaw = bee.getBodyYaw();
        float newBodyYaw = (currentBodyYaw + rotationSpeed) % 360f;
        bee.setBodyYaw(newBodyYaw);

        if (pollinationTicks >= 100) {
            bee.setHasNectar(true);
            pollinationTicks = 0;
        }
    }

    private void giveUpFlower() {
        ignoreFlower(targetFlower);
        targetFlower = null;
        bee.getPathfinder().stopPathfinding();
    }

    private void ignoreFlower(Block flower) {
        unreachableFlowers.put(flower, Bukkit.getCurrentTick() + UNREACHABLE_TICKS);
    }

    private void pauseSearch() {
        searchCooldown = ThreadLocalRandom.current().nextInt(MIN_SEARCH_COOLDOWN, MAX_SEARCH_COOLDOWN + 1);
    }

    private Block findNearestFlower() {
        int currentTick = Bukkit.getCurrentTick();
        unreachableFlowers.values().removeIf(retryTick -> retryTick <= currentTick);

        World world = bee.getWorld();
        int minY = world.getMinHeight();
        int maxY = world.getMaxHeight();
        Block origin = bee.getLocation().getBlock();
        for (int paths = 0; paths < MAX_PATHS_PER_SEARCH; paths++) {
            Block flower = SEARCH_BOX.nearest(origin, block -> block.getY() >= minY && block.getY() < maxY
                            && isLoadedFlower(block)
                            && !unreachableFlowers.containsKey(block))
                    .orElse(null);
            if (flower == null || canReach(flower)) {
                return flower;
            }
            ignoreFlower(flower);
        }
        return null;
    }

    // A flower can be a solid block: the path only has to end close enough to pollinate it.
    private boolean canReach(Block flower) {
        Location flowerLoc = flower.getLocation().toCenterLocation();
        if (bee.getLocation().distance(flowerLoc) <= POLLINATE_DISTANCE) {
            return true;
        }
        Pathfinder.PathResult path = bee.getPathfinder().findPath(flowerLoc);
        if (path == null || path.getFinalPoint() == null) {
            return false;
        }
        return path.getFinalPoint().toCenterLocation().distance(flowerLoc) <= POLLINATE_DISTANCE;
    }

    // Reading a block of an unloaded chunk would load it.
    private boolean isLoadedFlower(Block block) {
        return block.getWorld().isChunkLoaded(block.getX() >> 4, block.getZ() >> 4) && isFlower.test(block);
    }

    @Override
    public @NotNull GoalKey<@NotNull Bee> getKey() {
        return GoalKey.of(Bee.class, new NamespacedKey(plugin, "pollinate"));
    }

    @Override
    public @NotNull EnumSet<GoalType> getTypes() {
        return EnumSet.of(GoalType.MOVE, GoalType.LOOK);
    }
}
