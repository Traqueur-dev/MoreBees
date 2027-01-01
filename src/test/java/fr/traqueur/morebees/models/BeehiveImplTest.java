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
        return new BeeType(type, null, type, List.of("POPPY"), List.of("POPPY"), null, null, null);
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
    void theHoneyOfUnknownBeeTypesStaysSeparate() {
        BeehiveImpl beehive = new BeehiveImpl();
        beehive.addHoney(BeeType.unknown("old-bee"), 4);
        beehive.addHoney(BeeType.unknown("other-bee"), 2);
        beehive.addHoney(BeeType.NORMAL, 1);
        beehive.addHoney(BeeType.unknown("old-bee"), 1);

        assertEquals(5, beehive.getHoneyCombCount(BeeType.unknown("old-bee")));
        assertEquals(2, beehive.getHoneyCombCount(BeeType.unknown("other-bee")));
        assertEquals(1, beehive.getHoneyCombCount(BeeType.NORMAL));
    }

    @Test
    void aHarvestTakesTheCombsOfKnownTypesOnly() {
        BeehiveImpl beehive = new BeehiveImpl();
        beehive.addHoney(BeeType.NORMAL, 3);
        beehive.addHoney(BeeType.unknown("old-bee"), 4);

        assertEquals(Map.of(BeeType.NORMAL, 3), beehive.takeKnownHoney());
        assertEquals(Map.of(BeeType.unknown("old-bee"), 4), beehive.getHoneyCombCounts());
        assertEquals(Map.of(), beehive.takeKnownHoney());
    }
}
