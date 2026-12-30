package fr.traqueur.morebees.goals;

import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BeeMutateGoalTest {

    private static final int BEE_Y = 64;

    // A column of air with blocks at some heights: there is no server here.
    private static Block block(int y, Set<Integer> solid) {
        return (Block) Proxy.newProxyInstance(Block.class.getClassLoader(), new Class<?>[]{Block.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getY" -> y;
                    case "isEmpty" -> !solid.contains(y);
                    case "getRelative" -> block(y + ((BlockFace) args[0]).getModY(), solid);
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    private static Optional<Integer> heightUnderBee(Integer... solid) {
        return BeeMutateGoal.blockUnder(block(BEE_Y, Set.of(solid))).map(Block::getY);
    }

    @Test
    void findsTheBlockRightUnderTheBee() {
        assertEquals(Optional.of(BEE_Y - 1), heightUnderBee(BEE_Y - 1));
    }

    @Test
    void acceptsOneBlockOfAir() {
        assertEquals(Optional.of(BEE_Y - 2), heightUnderBee(BEE_Y - 2));
    }

    @Test
    void refusesTwoBlocksOfAir() {
        assertEquals(Optional.empty(), heightUnderBee(BEE_Y - 3));
    }

    @Test
    void doesNotLookThroughABlock() {
        assertEquals(Optional.of(BEE_Y - 1), heightUnderBee(BEE_Y - 1, BEE_Y - 2));
    }
}
