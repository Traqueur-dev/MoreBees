package fr.traqueur.morebees.api.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemIdTest {

    @Test
    void anUnknownItemIdIsNamedInTheError() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> Util.getItemFromId("plugin:missing_item"));

        assertTrue(error.getMessage().contains("'plugin:missing_item'"), error.getMessage());
    }
}
