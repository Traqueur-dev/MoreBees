package fr.traqueur.morebees.settings;

import fr.traqueur.morebees.api.models.BeeType;
import fr.traqueur.morebees.api.settings.BreedSettings;
import fr.traqueur.morebees.api.settings.GlobalSettings;
import fr.traqueur.morebees.api.settings.ItemStackWrapper;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NameCheckTest {

    private static final NameCheck CHECK = new NameCheck(
            Set.of("REDSTONE", "REDSTONE_BLOCK", "EMERALD"),
            Set.of("REDSTONE_BLOCK", "EMERALD_BLOCK", "REDSTONE_WIRE"),
            "plugin:ruby_flower"::equals);

    @Test
    void correctNamesAreNotReported() {
        assertEquals(List.of(), problems(List.of("REDSTONE", "EMERALD"), List.of("REDSTONE_BLOCK", "plugin:ruby_flower")));
    }

    @Test
    void aTypoIsReportedWithItsPlaceAndTheClosestName() {
        assertEquals(List.of(
                "config.yml, bee 'ruby-bee', foods: no item is named 'EMERLAD', did you mean EMERALD?",
                "config.yml, bee 'ruby-bee', flowers: no block is named 'REDSTONE_BLOK', did you mean REDSTONE_BLOCK?"
        ), problems(List.of("EMERLAD"), List.of("REDSTONE_BLOK")));
    }

    @Test
    void theNameOfAnItemIsNotTheOneOfABlock() {
        assertEquals(List.of("config.yml, bee 'ruby-bee', flowers: no block is named 'EMERALD'"),
                problems(List.of("EMERALD"), List.of("EMERALD")));
    }

    @Test
    void theMinecraftSpellingIsRecognised() {
        assertEquals(List.of("config.yml, bee 'ruby-bee', flowers: no block is named 'minecraft:emerald_block', did you mean EMERALD_BLOCK?"),
                problems(List.of(), List.of("minecraft:emerald_block")));
    }

    @Test
    void aNameCloseToNothingHasNoSuggestion() {
        assertEquals(List.of("config.yml, bee 'ruby-bee', flowers: no block is named 'other:thing'"),
                problems(List.of(), List.of("other:thing")));
    }

    private static List<String> problems(List<String> foods, List<String> flowers) {
        BeeType bee = new BeeType("ruby-bee", null, "Ruby Bee", foods, flowers, null, null, null);
        GlobalSettings settings = new GlobalSettings(false, "flying", List.of(bee), ItemStackWrapper.EMPTY, 10, ItemStackWrapper.EMPTY, null, true);
        return CHECK.problems(settings, new BreedSettings(List.of(), List.of()));
    }
}
