package fr.traqueur.morebees.api.models;

import org.bukkit.Color;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BeeTintTest {

    @Test
    void theColorOfABeeIsTheOneOfItsNameUnlessItHasItsOwn() {
        assertEquals(Color.fromRGB(0xFFAA00), bee("<gold>Gold Bee", null).tint());
        assertEquals(Color.fromRGB(0x123456), bee("The <bold><#123456>Ruby</bold> <red>Bee", null).tint());
        assertEquals(Color.fromRGB(0x00FF7F), bee("<gold>Gold Bee", "#00FF7F").tint());
        assertEquals(Color.fromRGB(0xFF5555), bee("<gold>Gold Bee", "red").tint());
    }

    @Test
    void aBeeWithoutColorLooksLikeTheOneOfMinecraft() {
        assertEquals(BeeType.NORMAL.tint(), bee("Ruby Bee", null).tint());
        assertEquals(BeeType.NORMAL.tint(), BeeType.unknown("old-bee").tint());
    }

    @Test
    void aColorThatCannotBeReadIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> bee("Ruby Bee", "reddish"));
        assertThrows(IllegalArgumentException.class, () -> bee("Ruby Bee", "#12"));
    }

    private static BeeType bee(String name, String color) {
        return new BeeType("ruby-bee", null, name, List.of("REDSTONE"), List.of("REDSTONE_BLOCK"), null, null, color);
    }
}
