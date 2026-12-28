package fr.traqueur.morebees.api.models;

import fr.traqueur.structura.api.Structura;
import fr.traqueur.structura.exceptions.StructuraException;
import org.bukkit.Location;
import org.bukkit.World;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConditionsTest {

    @Test
    void withoutConditionEverythingIsAllowed() {
        assertTrue(Conditions.NONE.test(world(0, false, false)));
        assertTrue(Conditions.NONE.test(world(18000, true, true)));
    }

    @Test
    void timeIsSplitAt13000() {
        Conditions day = Structura.parse("time: day", Conditions.class);
        Conditions night = Structura.parse("time: night", Conditions.class);

        assertTrue(day.test(world(0, false, false)));
        assertTrue(day.test(world(12999, false, false)));
        assertFalse(day.test(world(13000, false, false)));
        assertFalse(night.test(world(12999, false, false)));
        assertTrue(night.test(world(13000, false, false)));
        assertTrue(night.test(world(23999, false, false)));
    }

    @Test
    void rainIncludesThunder() {
        assertWeather("clear", true, false, false);
        assertWeather("rain", false, true, true);
        assertWeather("thunder", false, false, true);
    }

    @Test
    void everyConditionHasToBeMet() {
        Conditions conditions = Structura.parse("weather: rain\ntime: night", Conditions.class);

        assertTrue(conditions.test(world(18000, true, false)));
        assertFalse(conditions.test(world(18000, false, false)));
        assertFalse(conditions.test(world(6000, true, false)));
    }

    @Test
    void biomesAreMinecraftOnesByDefault() {
        Conditions conditions = Structura.parse("biomes: [lush_caves, 'minecraft:desert', 'pack:reef']", Conditions.class);

        assertEquals(List.of("minecraft:lush_caves", "minecraft:desert", "pack:reef"), conditions.biomes());
    }

    @Test
    void aWrongValueIsAMistakeInTheFile() {
        assertThrows(StructuraException.class, () -> Structura.parse("weather: snow", Conditions.class));
    }

    private static void assertWeather(String weather, boolean clear, boolean rain, boolean thunder) {
        Conditions conditions = Structura.parse("weather: " + weather, Conditions.class);
        assertEquals(clear, conditions.test(world(0, false, false)), weather + " when clear");
        // The thunder timer also runs without rain: this is not a thunderstorm
        assertEquals(clear, conditions.test(world(0, false, true)), weather + " when thunder without rain");
        assertEquals(rain, conditions.test(world(0, true, false)), weather + " when rain");
        assertEquals(thunder, conditions.test(world(0, true, true)), weather + " when thunder");
    }

    private static Location world(long time, boolean storm, boolean thunder) {
        World world = (World) Proxy.newProxyInstance(World.class.getClassLoader(), new Class<?>[]{World.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getTime" -> time;
                    case "hasStorm" -> storm;
                    case "isThundering" -> thunder;
                    default -> throw new UnsupportedOperationException(method.getName());
                });
        return new Location(world, 0, 64, 0);
    }
}
