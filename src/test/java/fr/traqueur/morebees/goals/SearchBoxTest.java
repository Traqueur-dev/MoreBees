package fr.traqueur.morebees.goals;

import org.bukkit.block.Block;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SearchBoxTest {

    private static final Position ORIGIN = new Position(100, 64, -100);

    private final SearchBox box = new SearchBox(10, 5);

    private record Position(int x, int y, int z) {

        Position plus(int dx, int dy, int dz) {
            return new Position(x + dx, y + dy, z + dz);
        }

        int distanceSquared(Position other) {
            int dx = x - other.x, dy = y - other.y, dz = z - other.z;
            return dx * dx + dy * dy + dz * dz;
        }

        // A block that only knows its position: there is no server here.
        Block block() {
            return (Block) Proxy.newProxyInstance(Block.class.getClassLoader(), new Class<?>[]{Block.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "getX" -> x;
                        case "getY" -> y;
                        case "getZ" -> z;
                        case "getRelative" -> plus((int) args[0], (int) args[1], (int) args[2]).block();
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }

        static Position of(Block block) {
            return new Position(block.getX(), block.getY(), block.getZ());
        }
    }

    private Optional<Position> nearest(Position... flowers) {
        Set<Position> positions = Set.of(flowers);
        return box.nearest(ORIGIN.block(), block -> positions.contains(Position.of(block))).map(Position::of);
    }

    @Test
    void readsEveryBlockOfTheBoxOnceFromTheNearestToTheFarthest() {
        List<Position> read = new ArrayList<>();
        box.nearest(ORIGIN.block(), block -> {
            read.add(Position.of(block));
            return false;
        });

        assertEquals(21 * 11 * 21, read.size());
        assertEquals(read.size(), new HashSet<>(read).size());
        assertEquals(ORIGIN, read.getFirst());
        for (int i = 1; i < read.size(); i++) {
            assertTrue(read.get(i - 1).distanceSquared(ORIGIN) <= read.get(i).distanceSquared(ORIGIN));
        }
    }

    @Test
    void findsFlowersOfTheColumnOfTheOrigin() {
        assertEquals(Optional.of(ORIGIN), nearest(ORIGIN));
        assertEquals(Optional.of(ORIGIN.plus(0, -5, 0)), nearest(ORIGIN.plus(0, -5, 0)));
        assertEquals(Optional.of(ORIGIN.plus(0, 5, 0)), nearest(ORIGIN.plus(0, 5, 0)));
    }

    @Test
    void choosesTheNearestFlowerOnAnyAxis() {
        Position corner = ORIGIN.plus(3, 0, 3);
        Position above = ORIGIN.plus(0, 4, 0);

        assertEquals(Optional.of(above), nearest(corner, above));
    }

    @Test
    void ignoresFlowersOutsideTheBox() {
        assertEquals(Optional.empty(), nearest(ORIGIN.plus(11, 0, 0), ORIGIN.plus(0, 6, 0), ORIGIN.plus(0, 0, -11)));
        assertEquals(Optional.of(ORIGIN.plus(-10, 5, 10)), nearest(ORIGIN.plus(-10, 5, 10)));
    }

    @Test
    void stopsAtTheFirstMatch() {
        List<Block> read = new ArrayList<>();
        box.nearest(ORIGIN.block(), read::add);

        assertEquals(1, read.size());
    }
}
