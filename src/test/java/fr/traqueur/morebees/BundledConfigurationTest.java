package fr.traqueur.morebees;

import fr.traqueur.morebees.api.Messages;
import fr.traqueur.morebees.api.models.BeeType;
import fr.traqueur.morebees.api.models.Tool;
import fr.traqueur.morebees.api.models.Upgrade;
import fr.traqueur.morebees.api.models.UpgradeDisplay;
import fr.traqueur.morebees.api.settings.GlobalSettings;
import fr.traqueur.morebees.api.settings.ItemStackWrapper;
import fr.traqueur.morebees.api.settings.UpgradeSettings;
import fr.traqueur.structura.api.Structura;
import fr.traqueur.structura.exceptions.StructuraException;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks the files shipped in the jar, the ones a server gets on its first start.
 */
class BundledConfigurationTest {

    private static final List<String> RECIPES = List.of("beebox", "beejar", "upgrade-1", "upgrade-2", "upgrade-3");

    @Test
    void configLoadsWithUniqueBeeTypesAndExistingMaterials() {
        GlobalSettings settings = globalSettings();

        assertTrue(settings.bees().size() > 1, "no bee type besides the normal one");
        assertEquals(settings.bees().size(), settings.bees().stream().map(BeeType::type).distinct().count(),
                "two bees share the same type");

        for (BeeType bee : settings.bees()) {
            if (bee == BeeType.NORMAL) {
                continue; // Built in: no food, flower or product of its own
            }
            Stream.concat(bee.foods().stream(), bee.flowers().stream()).forEach(BundledConfigurationTest::assertMaterial);
            Stream.of(bee.product().honey(), bee.product().honeyBlock(), bee.product().additional())
                    .map(ItemStackWrapper::material)
                    .forEach(BundledConfigurationTest::assertMaterial);
        }
        assertMaterial(settings.beeBox().material());
        assertMaterial(settings.beeJar().material());
        assertTrue(settings.beeBoxSize() > 0);
    }

    @Test
    void normalBeeTypeIsKnownWithoutBeingDeclared() {
        assertTrue(globalSettings().contains("normal", "redstone-bee"));
        assertFalse(globalSettings().contains("unknown-bee"));
    }

    @Test
    void upgradesLoadWithUniqueIdsAndUsableValues() {
        UpgradeSettings settings = upgradeSettings();

        assertFalse(settings.upgrades().isEmpty());
        assertEquals(settings.upgrades().size(), settings.upgrades().stream().map(Upgrade::id).distinct().count(),
                "two upgrades share the same id");

        for (Upgrade upgrade : settings.upgrades()) {
            assertMaterial(upgrade.item().material());
            assertTrue(upgrade.maxBees() > 0, upgrade.id());
            assertTrue(upgrade.productionMultiplier() > 0, upgrade.id());
        }
    }

    // BeeType and Upgrade tell the ids missing from the files by these two fields.
    @Test
    void theProductOfABeeAndTheItemOfAnUpgradeAreRequired() {
        assertThrows(StructuraException.class, () -> Structura.parse("""
                type: iron-bee
                display-name: Iron Bee
                foods: [IRON_INGOT]
                flowers: [IRON_BLOCK]
                """, BeeType.class));
        assertThrows(StructuraException.class, () -> Structura.parse("""
                id: level-1
                max-bees: 3
                production-multiplier: 1.5
                produce-blocks: false
                """, Upgrade.class));

        assertTrue(globalSettings().bees().stream().noneMatch(BeeType::isUnknown));
        assertTrue(upgradeSettings().upgrades().stream().noneMatch(Upgrade::isUnknown));
    }

    @Test
    void theDisplayOfAnUpgradeIsOptionalAndSoIsEachOfItsValues() {
        assertTrue(upgradeSettings().upgrades().stream().allMatch(upgrade -> upgrade.display().equals(UpgradeDisplay.DEFAULT)));

        assertEquals(new UpgradeDisplay(1, UpgradeDisplay.DEFAULT.offsetX(), UpgradeDisplay.DEFAULT.offsetY()),
                upgradeWithDisplay("{scale: 1.0}").display());
        assertEquals(new UpgradeDisplay(1.5, 0, -0.25),
                upgradeWithDisplay("{scale: 1.5, offset-x: 0, offset-y: -0.25}").display());
        assertThrows(StructuraException.class, () -> upgradeWithDisplay("{scale: 0}"));
        assertThrows(StructuraException.class, () -> upgradeWithDisplay("{offset-x: .nan}"));
    }

    private static Upgrade upgradeWithDisplay(String display) {
        return Structura.parse("""
                id: level-1
                max-bees: 3
                production-multiplier: 1.5
                produce-blocks: false
                item:
                  material: COPPER_INGOT
                display: %s
                """.formatted(display), Upgrade.class);
    }

    @Test
    void messagesFileHasExactlyOneEntryPerMessage() throws IOException {
        // Fails when a constant has no entry in the file
        assertDoesNotThrow(() -> Structura.loadEnumFromResource("/messages.yml", Messages.class));

        // Structura ignores unknown keys, so a typo or a removed message has to be checked apart
        List<String> expected = Arrays.stream(Messages.values())
                .map(message -> message.name().toLowerCase().replace('_', '-'))
                .sorted()
                .toList();
        assertEquals(expected, yaml("/messages.yml").keySet().stream().sorted().toList());
    }

    // BreedSettings cannot be built here: its records ask the running plugin for the bee types.
    @Test
    @SuppressWarnings("unchecked")
    void breedsAndMutationsOnlyUseDeclaredBeeTypes() throws IOException {
        GlobalSettings settings = globalSettings();
        Map<String, Object> file = yaml("/breeds.yml");

        List<Map<String, Object>> breeds = (List<Map<String, Object>>) file.get("breeds");
        for (Map<String, Object> breed : breeds) {
            List<String> parents = (List<String>) breed.get("parents");
            assertEquals(2, parents.size(), "a breed needs two parents: " + breed);

            List<String> types = new ArrayList<>(parents);
            types.add((String) breed.get("child"));
            assertTrue(settings.contains(types.toArray(String[]::new)), "unknown bee type in " + breed);

            double chance = ((Number) breed.get("chance")).doubleValue();
            assertTrue(chance >= 0 && chance <= 1, "chance out of range in " + breed);
        }

        List<Map<String, Object>> mutations = (List<Map<String, Object>>) file.get("mutations");
        for (Map<String, Object> mutation : mutations) {
            assertTrue(settings.contains((String) mutation.get("parent"), (String) mutation.get("child")),
                    "unknown bee type in " + mutation);
            ((List<String>) mutation.get("blocks")).forEach(BundledConfigurationTest::assertMaterial);
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void recipesOnlyReferToExistingItems() throws IOException {
        UpgradeSettings upgrades = upgradeSettings();
        List<String> tools = Arrays.stream(Tool.values()).map(Enum::name).collect(Collectors.toList());

        for (String recipe : RECIPES) {
            Map<String, Object> file = yaml("/recipes/" + recipe + ".yml");
            List<String> items = new ArrayList<>();
            items.add((String) ((Map<String, Object>) file.get("result")).get("item"));
            items.addAll(((Map<String, String>) file.get("ingredients")).values());

            for (String item : items) {
                if (item.startsWith("morebees:")) {
                    String id = item.substring("morebees:".length());
                    assertTrue(tools.contains(id.toUpperCase(Locale.ROOT)) || upgrades.getUpgrade(id).isPresent(),
                            recipe + " refers to an unknown item: " + item);
                } else if (!item.startsWith("#")) {
                    assertMaterial(item.toUpperCase(Locale.ROOT));
                }
            }
        }
    }

    private static GlobalSettings globalSettings() {
        return Structura.loadFromResource("/config.yml", GlobalSettings.class);
    }

    private static UpgradeSettings upgradeSettings() {
        return Structura.loadFromResource("/upgrades.yml", UpgradeSettings.class);
    }

    private static void assertMaterial(String name) {
        assertNotNull(Material.getMaterial(name), "unknown material: " + name);
    }

    private static Map<String, Object> yaml(String resource) throws IOException {
        try (InputStream stream = BundledConfigurationTest.class.getResourceAsStream(resource)) {
            assertNotNull(stream, "missing resource: " + resource);
            return new Yaml().load(stream);
        }
    }
}
