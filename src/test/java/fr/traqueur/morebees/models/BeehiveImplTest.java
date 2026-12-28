package fr.traqueur.morebees.models;

import fr.traqueur.morebees.api.models.BeeType;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BeehiveImplTest {

    private static final BeeType IRON = beeType("iron-bee");
    private static final BeeType GOLD = beeType("gold-bee");

    private static BeeType beeType(String type) {
        return new BeeType(type, null, type, List.of("POPPY"), List.of("POPPY"), null, null);
    }

    @Test
    void addHoneyStoresTheGivenAmount() {
        BeehiveImpl beehive = new BeehiveImpl();

        beehive.addHoney(IRON, 10);
        beehive.addHoney(IRON, 5);
        beehive.addHoney(GOLD, 1);

        assertEquals(Map.of(IRON, 15, GOLD, 1), beehive.getHoneyCombCounts());
    }

    @Test
    void removingEverythingStoredForgetsTheBeeType() {
        BeehiveImpl beehive = new BeehiveImpl();
        beehive.addHoney(IRON, 5);
        beehive.addHoney(GOLD, 3);

        beehive.removeHoney(IRON, 5);
        beehive.removeHoney(GOLD, 1);

        assertEquals(Map.of(GOLD, 2), beehive.getHoneyCombCounts());
        assertEquals(0, beehive.getHoneyCombCount(IRON));
    }

    @Test
    void dropAmountIsRoundedDown() {
        assertEquals(7, BeehiveImpl.dropAmount(5, 1.5));
        assertEquals(10, BeehiveImpl.dropAmount(5, 2.0));
        assertEquals(0, BeehiveImpl.dropAmount(1, 0.5));
        assertEquals(0, BeehiveImpl.dropAmount(0, 1.5));
    }

    @Test
    void dropAmountLosesNothingToFloatingPointErrors() {
        assertEquals(11, BeehiveImpl.dropAmount(10, 1.1));
        // 100 * 0.29 and 100 * 0.58 are just below the whole number with doubles
        assertEquals(29, BeehiveImpl.dropAmount(100, 0.29));
        assertEquals(58, BeehiveImpl.dropAmount(100, 0.58));
    }
}
