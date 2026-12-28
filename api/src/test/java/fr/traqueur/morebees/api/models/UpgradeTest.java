package fr.traqueur.morebees.api.models;

import fr.traqueur.morebees.api.settings.ItemStackWrapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UpgradeTest {

    @Test
    void dropAmountIsRoundedDown() {
        assertEquals(7, upgrade(1.5).dropAmount(5));
        assertEquals(10, upgrade(2.0).dropAmount(5));
        assertEquals(0, upgrade(0.5).dropAmount(1));
        assertEquals(0, upgrade(1.5).dropAmount(0));
    }

    @Test
    void dropAmountLosesNothingToFloatingPointErrors() {
        assertEquals(11, upgrade(1.1).dropAmount(10));
        // 100 * 0.29 and 100 * 0.58 are just below the whole number with doubles
        assertEquals(29, upgrade(0.29).dropAmount(100));
        assertEquals(58, upgrade(0.58).dropAmount(100));
    }

    private static Upgrade upgrade(double productionMultiplier) {
        return new Upgrade("test", ItemStackWrapper.EMPTY, 3, productionMultiplier, false);
    }
}
