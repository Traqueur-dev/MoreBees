package fr.traqueur.morebees.api.settings;

import fr.traqueur.morebees.api.models.BeeType;
import fr.traqueur.morebees.api.models.Upgrade;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettingsLookupTest {

    private static final BeeType IRON = bee("iron-bee");
    private static final BeeType GOLD = bee("gold-bee");

    private static final GlobalSettings SETTINGS = new GlobalSettings(false, "flying", List.of(IRON, GOLD),
            ItemStackWrapper.EMPTY, 10, ItemStackWrapper.EMPTY, null, true);

    @Test
    void beeTypeIsFoundByItsExactId() {
        assertEquals(Optional.of(GOLD), SETTINGS.getBeeType("gold-bee"));
        assertEquals(Optional.empty(), SETTINGS.getBeeType("GOLD-BEE"));
        assertEquals(Optional.empty(), SETTINGS.getBeeType("emerald-bee"));
    }

    @Test
    void containsNeedsEveryRequestedType() {
        assertTrue(SETTINGS.contains("iron-bee", "gold-bee"));
        assertFalse(SETTINGS.contains("iron-bee", "emerald-bee"));
    }

    @Test
    void normalIsAlwaysInTheBeeList() {
        assertEquals(List.of(IRON, GOLD, BeeType.NORMAL), SETTINGS.bees());
    }

    @Test
    void aDeclaredNormalTypeIsReplacedByTheBuiltInOne() {
        GlobalSettings settings = new GlobalSettings(false, "flying", List.of(bee("normal"), IRON),
                ItemStackWrapper.EMPTY, 10, ItemStackWrapper.EMPTY, null, true);

        assertEquals(List.of(IRON, BeeType.NORMAL), settings.bees());
        assertEquals(Optional.of(BeeType.NORMAL), settings.getBeeType("normal"));
    }

    @Test
    void upgradeIsFoundByItsId() {
        Upgrade first = new Upgrade("level-1", ItemStackWrapper.EMPTY, 3, 1.5, false);
        Upgrade second = new Upgrade("level-2", ItemStackWrapper.EMPTY, 6, 2.0, false);
        UpgradeSettings settings = new UpgradeSettings(List.of(first, second));

        assertEquals(Optional.of(second), settings.getUpgrade("level-2"));
        assertEquals(Optional.empty(), settings.getUpgrade("level-3"));
    }

    private static BeeType bee(String type) {
        return new BeeType(type, null, type, List.of("IRON_INGOT"), List.of("IRON_BLOCK"), null, null, null);
    }
}
