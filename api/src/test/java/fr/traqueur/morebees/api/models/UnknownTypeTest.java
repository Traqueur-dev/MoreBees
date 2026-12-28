package fr.traqueur.morebees.api.models;

import fr.traqueur.morebees.api.settings.BreedSettings;
import fr.traqueur.morebees.api.settings.ItemStackWrapper;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UnknownTypeTest {

    private static final BeeType IRON = new BeeType("iron-bee", null, "Iron Bee", List.of("IRON_INGOT"), List.of("IRON_BLOCK"),
            new BeeType.Product(ItemStackWrapper.EMPTY, ItemStackWrapper.EMPTY, ItemStackWrapper.EMPTY), null);

    @Test
    void onlyTheTypesMissingFromTheConfigAreUnknown() {
        assertTrue(BeeType.unknown("old-bee").isUnknown());
        assertFalse(IRON.isUnknown());
        assertFalse(BeeType.NORMAL.isUnknown());
    }

    @Test
    void unknownBeeTypesAreToldApartByTheirId() {
        BeeType old = BeeType.unknown("old-bee");

        assertEquals("old-bee", old.type());
        assertEquals(Map.of(old, 5), Map.of(BeeType.unknown("old-bee"), 5));
        assertNotEquals(old, BeeType.unknown("other-bee"));
        assertNotEquals(old, BeeType.NORMAL);
    }

    @Test
    void theProductsOfAnUnknownBeeTypeCannotBeBuilt() {
        BeeType old = BeeType.unknown("old-bee");

        assertThrows(IllegalStateException.class, () -> old.honey(1, false));
        assertThrows(IllegalStateException.class, () -> old.honey(1, true));
        assertThrows(IllegalStateException.class, old::productItem);
    }

    @Test
    void anUnknownUpgradeKeepsItsIdAndHasNoEffect() {
        Upgrade old = Upgrade.unknown("old-upgrade");

        assertTrue(old.isUnknown());
        assertEquals("old-upgrade", old.id());
        assertEquals(Upgrade.NONE.maxBees(), old.maxBees());
        assertEquals(7, old.dropAmount(7));
        assertFalse(old.produceBlocks());
        assertNotEquals(Upgrade.NONE, old);
        assertThrows(IllegalStateException.class, old::build);
    }

    @Test
    void anUpgradeOfTheConfigIsKnownWhateverItsItem() {
        assertFalse(Upgrade.NONE.isUnknown());
        assertFalse(new Upgrade("level-1", ItemStackWrapper.EMPTY, 3, 1.5, false).isUnknown());
    }

    @Test
    void anUnknownBeeDoesNotMutate() {
        BreedSettings settings = new BreedSettings(List.of(), null);

        assertEquals(Optional.empty(), settings.getMutation(BeeType.unknown("old-bee"), null));
    }
}
