package fr.traqueur.morebees.goals;

import org.bukkit.block.Block;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * A box of blocks centered on an origin, read from the nearest block to the farthest.
 * The order only depends on the size of the box, so one instance can serve every bee.
 */
public class SearchBox {

    private final List<Offset> offsets;

    /**
     * @param horizontal how far the box goes from the origin on the x and z axes
     * @param vertical   how far the box goes from the origin on the y axis
     */
    public SearchBox(int horizontal, int vertical) {
        List<Offset> box = new ArrayList<>();
        for (int x = -horizontal; x <= horizontal; x++) {
            for (int y = -vertical; y <= vertical; y++) {
                for (int z = -horizontal; z <= horizontal; z++) {
                    box.add(new Offset(x, y, z));
                }
            }
        }
        box.sort(Comparator.comparingInt(Offset::distanceSquared));
        this.offsets = List.copyOf(box);
    }

    /**
     * Finds the block of the box nearest to the origin, the origin included.
     *
     * @param origin the center of the box
     * @param filter the condition the block must match
     * @return the nearest matching block, or empty if no block of the box matches
     */
    public Optional<Block> nearest(Block origin, Predicate<Block> filter) {
        for (Offset offset : this.offsets) {
            Block block = origin.getRelative(offset.x(), offset.y(), offset.z());
            if (filter.test(block)) {
                return Optional.of(block);
            }
        }
        return Optional.empty();
    }

    private record Offset(int x, int y, int z) {

        private int distanceSquared() {
            return x * x + y * y + z * z;
        }
    }
}
