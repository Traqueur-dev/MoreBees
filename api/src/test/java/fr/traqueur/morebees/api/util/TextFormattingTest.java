package fr.traqueur.morebees.api.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TextFormattingTest {

    @Test
    void formattersReplaceEveryOccurrenceOfTheirPlaceholder() {
        String text = "%amount% bees, %amount% of %type%";
        for (Formatter formatter : Formatter.all("amount", 3, "type", "iron")) {
            // These formatters hold plain values, they do not use the plugin
            text = formatter.handle(null, text);
        }

        assertEquals("3 bees, 3 of iron", text);
    }

    @Test
    void formattersKeepRegexCharactersOfTheValueAsTheyAre() {
        Formatter formatter = Formatter.format("name", "$1 bee \\ $");

        assertEquals("a $1 bee \\ $ here", formatter.handle(null, "a %name% here"));
    }

    @Test
    void formattersNeedPairsWithAStringPlaceholder() {
        assertThrows(IllegalArgumentException.class, () -> Formatter.all("amount"));
        assertThrows(IllegalArgumentException.class, () -> Formatter.all(1, "amount"));
    }

    @Test
    void loreIsSplitOnNewLinesWithoutEmptyLinesNorItalic() {
        List<Component> lore = Util.parseLore(List.of("first\nsecond", "", "<red>third"));

        assertEquals(List.of("first", "second", "third"),
                lore.stream().map(PlainTextComponentSerializer.plainText()::serialize).toList());
        lore.forEach(line -> assertEquals(TextDecoration.State.FALSE, line.decoration(TextDecoration.ITALIC)));
    }
}
