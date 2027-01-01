package fr.traqueur.morebees;

import fr.traqueur.morebees.api.Messages;
import fr.traqueur.morebees.api.models.BeeType;
import fr.traqueur.morebees.api.models.Tool;
import fr.traqueur.morebees.api.models.Upgrade;
import fr.traqueur.morebees.api.models.UpgradeDisplay;
import fr.traqueur.morebees.api.settings.CentrifugeSettings;
import fr.traqueur.morebees.api.settings.GlobalSettings;
import fr.traqueur.morebees.api.settings.ItemStackWrapper;
import fr.traqueur.morebees.api.settings.UpgradeSettings;
import fr.traqueur.structura.api.Structura;
import fr.traqueur.structura.exceptions.StructuraException;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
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

    private static final List<String> RECIPES = List.of("beebox", "beejar", "upgrade-1", "upgrade-2", "upgrade-3",
            "centrifuge", "large-centrifuge", "elite-centrifuge");
    private static final List<String> MACHINES = List.of("centrifuge", "large-centrifuge", "elite-centrifuge");
    private static final Path MENU_PACK = Path.of("examples/menu-resource-pack");
    private static final Path TOOL_PACK = Path.of("examples/tool-resource-pack");
    private static final Pattern MENU = Pattern.compile("menu:\\R(?: .*\\R)+");
    private static final Pattern STRUCTURE_MODEL = Pattern.compile("  model: .*\\R");
    private static final Map<String, Path> PACK_ASSETS = Map.of(
            "nexo", Path.of("examples/item-plugins/nexo/plugins/Nexo/pack/assets/morebees"),
            "oraxen", Path.of("examples/item-plugins/oraxen/plugins/Oraxen/pack/assets/morebees"),
            "itemsadder", Path.of("examples/item-plugins/itemsadder/plugins/ItemsAdder/contents/morebees/resourcepack/assets/morebees"),
            "craftengine", Path.of("examples/item-plugins/craftengine/plugins/CraftEngine/resources/morebees/resourcepack/assets/morebees"));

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
                    assertTrue(tools.contains(id.toUpperCase(Locale.ROOT)) || upgrades.getUpgrade(id).isPresent() || MACHINES.contains(id),
                            recipe + " refers to an unknown item: " + item);
                } else if (!item.startsWith("#")) {
                    assertMaterial(item.toUpperCase(Locale.ROOT));
                }
            }
        }
    }

    @Test
    void centrifugeLoadsAndItsByProductsUseSlotsOfTheMachines() throws IOException {
        CentrifugeSettings settings = Structura.loadFromResource("/centrifuge.yml", CentrifugeSettings.class);

        assertFalse(settings.combCrafting());
        assertTrue(settings.bees().isEmpty());
        for (String machine : MACHINES) {
            Map<String, Object> file = yaml("/machines/" + machine + ".yml");
            assertEquals("combs", file.get("processor"), machine);
            String slots = ((Map<?, ?>) file.get("menu")).get("slots").toString();
            for (CentrifugeSettings.ByProduct product : settings.byProducts()) {
                assertMaterial(product.item().material());
                assertTrue(product.consumes() == null || slots.contains("name=" + product.consumes()), machine);
            }
        }
    }

    @Test
    void theExamplePacksOnlyChangeTheLookOfTheMachinesAndOfTheUpgrades() throws IOException {
        Map<String, String> packs = Map.of("nexo", "nexo:", "oraxen", "oraxen:", "itemsadder", "itemsadder:morebees:", "craftengine", "craftengine:morebees:");
        for (Map.Entry<String, String> pack : packs.entrySet()) {
            for (String machine : MACHINES) {
                String expected = resource("/machines/" + machine + ".yml")
                        .replaceFirst("block: \\w+", "block: " + pack.getValue() + machine.replace('-', '_'))
                        .replaceFirst("C: (iron|gold)_block", "C: " + pack.getValue() + "$1_casing");
                Path file = Path.of("examples/item-plugins", pack.getKey(), "plugins/MoreBees/machines", machine + ".yml");
                String actual = Files.readString(file);
                assertEquals(withoutMenu(expected), STRUCTURE_MODEL.matcher(withoutMenu(actual)).replaceFirst(""), file.toString());
                assertEquals(menu(Files.readString(MENU_PACK.resolve("machines").resolve(machine + ".yml"))), menu(actual), file.toString());
            }
            String upgrades = Files.readString(Path.of("examples/item-plugins", pack.getKey(), "plugins/MoreBees/upgrades.yml"));
            assertEquals(resource("/upgrades.yml").replaceAll("material: \\w+", ""),
                    upgrades.replaceAll("material: [\\w:]+", "").replaceAll("  display:\\R(?:    .*\\R)+", ""), pack.getKey());
        }
    }

    @Test
    void thePacksHaveTheModelOfEveryCompleteMachine() throws IOException {
        for (Map.Entry<String, Path> pack : PACK_ASSETS.entrySet()) {
            for (String machine : List.of("large-centrifuge", "elite-centrifuge")) {
                Map<String, Object> file = new Yaml().load(Files.readString(
                        Path.of("examples/item-plugins", pack.getKey(), "plugins/MoreBees/machines", machine + ".yml")));
                Map<?, ?> structure = (Map<?, ?>) file.get("structure");
                Map<?, ?> model = (Map<?, ?>) structure.get("model");
                Map<?, ?> shown = (Map<?, ?>) definition(pack.getValue().resolve("items").resolve(path(model.get("name")) + ".json"));
                Map<String, Object> drawn = new Yaml().load(Files.readString(
                        pack.getValue().resolve("models").resolve(path(shown.get("model")) + ".json")));

                for (Object texture : ((Map<?, ?>) drawn.get("textures")).values()) {
                    assertTrue(Files.exists(pack.getValue().resolve("textures").resolve(path(texture) + ".png")), texture.toString());
                }
                assertEquals(sizeOf(structure), sizeOf(drawn, (int) model.get("scale")), machine);
            }
        }
    }

    /** The blocks of a structure: its width, its height and its depth. */
    private static List<Integer> sizeOf(Map<?, ?> structure) {
        List<List<String>> layers = (List<List<String>>) structure.get("layers");
        return List.of(layers.getFirst().getFirst().length(), layers.size(), layers.getFirst().size());
    }

    private static List<Integer> sizeOf(Map<String, Object> model, int scale) {
        Map<?, ?> box = (Map<?, ?>) ((List<?>) model.get("elements")).getFirst();
        List<Integer> from = (List<Integer>) box.get("from");
        List<Integer> to = (List<Integer>) box.get("to");
        return Stream.of(0, 1, 2).map(axis -> (to.get(axis) - from.get(axis)) * scale / 16).toList();
    }

    @Test
    void theMenusOfThePacksKeepTheSlotsOfTheMachines() throws IOException {
        for (String machine : MACHINES) {
            String bundled = resource("/machines/" + machine + ".yml");
            String skinned = Files.readString(MENU_PACK.resolve("machines").resolve(machine + ".yml"));
            assertEquals(withoutMenu(bundled), withoutMenu(skinned), machine);

            List<String> rows = layout(skinned);
            assertTrue(rows.stream().allMatch(row -> row.length() == 9), machine);
            for (String letter : List.of("I", "O", "F", "A", "B")) {
                assertEquals(count(layout(bundled), letter), count(rows, letter), machine + ": " + letter);
            }
        }
    }

    @Test
    void theMenuPackHasEveryImageAndModelItUses() throws IOException {
        Path assets = MENU_PACK.resolve("assets/morebees");
        Map<String, Integer> heights = new HashMap<>();
        Map<String, Object> font = new Yaml().load(Files.readString(assets.resolve("font/menu.json")));
        for (Map<?, ?> provider : (List<Map<?, ?>>) font.get("providers")) {
            if (provider.get("type").equals("bitmap")) {
                BufferedImage image = ImageIO.read(assets.resolve("textures").resolve(path(provider.get("file"))).toFile());
                assertEquals(162, image.getWidth());
                assertEquals(provider.get("height"), image.getHeight());
                heights.put(((List<?>) provider.get("chars")).getFirst().toString(), image.getHeight());
            }
        }
        for (String machine : MACHINES) {
            String file = Files.readString(MENU_PACK.resolve("machines").resolve(machine + ".yml"));
            Matcher letter = Pattern.compile("<font:morebees:menu>\\((.)\\)</font>").matcher(file);
            assertTrue(letter.find(), machine);
            assertEquals(layout(file).size() * 18, heights.get(letter.group(1)), machine);

            Matcher arrow = Pattern.compile("model: \"morebees:(\\w+)\"").matcher(file);
            assertTrue(arrow.find(), machine);
            String definition = Files.readString(assets.resolve("items").resolve(arrow.group(1) + ".json"));
            List<String> models = Pattern.compile("\"(morebees:item/[^\"]+)\"").matcher(definition).results().map(model -> model.group(1)).toList();
            assertTrue(models.size() > 1, machine);
            for (String model : models) {
                String content = Files.readString(assets.resolve("models").resolve(path(model) + ".json"));
                Map<String, Object> read = new Yaml().load(content);
                for (Object texture : ((Map<?, ?>) read.get("textures")).values()) {
                    assertTrue(Files.exists(assets.resolve("textures").resolve(path(texture) + ".png")), model);
                }
            }
        }
    }

    @Test
    void everyPackHasTheSameMenusAndTools() throws IOException {
        assertCopiedInEveryPack(MENU_PACK.resolve("assets"), MENU_PACK.resolve("assets"));
        assertCopiedInEveryPack(TOOL_PACK.resolve("assets"), TOOL_PACK.resolve("assets/morebees"));
    }

    @Test
    void theToolsLookTheSameInEveryPack() throws IOException {
        Map<String, Object> nexo = new Yaml().load(Files.readString(Path.of("examples/item-plugins/nexo/plugins/Nexo/items/morebees.yml")));
        Map<String, Object> oraxen = new Yaml().load(Files.readString(Path.of("examples/item-plugins/oraxen/plugins/Oraxen/items/morebees.yml")));
        Map<String, Object> itemsAdder = new Yaml().load(Files.readString(Path.of("examples/item-plugins/itemsadder/plugins/ItemsAdder/contents/morebees/configs/morebees.yml")));
        Map<String, Object> craftEngine = new Yaml().load(Files.readString(Path.of("examples/item-plugins/craftengine/plugins/CraftEngine/resources/morebees/configuration/morebees.yml")));

        for (Map.Entry<String, String> tool : Map.of("bee_jar", "glass_bottle", "bee_box", "paper").entrySet()) {
            String id = tool.getKey();
            Map<?, ?> vanilla = (Map<?, ?>) definition(TOOL_PACK.resolve("assets/minecraft/items/" + tool.getValue() + ".json"));
            Object look = ((Map<?, ?>) ((List<?>) vanilla.get("entries")).getFirst()).get("model");
            assertLook(look);

            assertEquals(look, definition(Path.of("examples/item-plugins/nexo/plugins/Nexo/pack/assets/morebees/items", id + ".json")));
            assertEquals(look, definition(PACK_ASSETS.get("oraxen").resolve("items").resolve(id + ".json")));
            assertEquals(look, definition(Path.of("examples/item-plugins/itemsadder/plugins/ItemsAdder/contents/morebees/resourcepack/assets/morebees/items", id + ".json")));
            assertEquals(look, craftEngineLook(((Map<?, ?>) ((Map<?, ?>) craftEngine.get("items")).get("morebees:" + id)).get("model")));

            assertEquals(Map.of("item_model", "morebees:" + id), ((Map<?, ?>) nexo.get(id)).get("Components"));
            assertEquals(Map.of("item_model", "morebees:" + id), ((Map<?, ?>) oraxen.get(id)).get("components"));
            assertEquals("morebees:" + id, ((Map<?, ?>) ((Map<?, ?>) itemsAdder.get("items")).get(id)).get("item_model"));
        }
    }

    @Test
    void everyBeeHasItsHoneycombAndItsHoneyBlockInEveryPack() throws IOException {
        for (Map.Entry<String, Path> pack : PACK_ASSETS.entrySet()) {
            String items = itemsOf(pack.getKey());
            for (BeeType bee : globalSettings().bees()) {
                if (bee.product() == null) {
                    continue;
                }
                String name = bee.type().replace("-bee", "");
                for (String file : List.of("item/" + name + "_honeycomb", "block/" + name + "_honey_block")) {
                    String id = file.substring(file.indexOf('/') + 1);
                    Path texture = pack.getValue().resolve("textures").resolve(file + ".png");
                    BufferedImage image = ImageIO.read(texture.toFile());
                    assertEquals(16, image.getWidth(), texture.toString());
                    assertEquals(16, image.getHeight(), texture.toString());
                    assertEquals(-1, Files.mismatch(PACK_ASSETS.get("nexo").resolve("textures").resolve(file + ".png"), texture), texture.toString());

                    // A honey block that was placed is the item of the plugin: without the type of its bee, MoreBees would refuse it
                    Matcher item = Pattern.compile("(?m)^ *(?:morebees:)?" + id + ":\\R((?:.+\\R)+)").matcher(items);
                    assertTrue(item.find(), pack.getKey() + ": " + id);
                    assertTrue(item.group(1).contains("morebees:bee_type") && item.group(1).contains(bee.type()), pack.getKey() + ": " + id);
                }
            }
        }
    }

    private static String itemsOf(String pack) throws IOException {
        StringBuilder items = new StringBuilder();
        try (Stream<Path> walk = Files.walk(Path.of("examples/item-plugins", pack))) {
            for (Path file : walk.filter(path -> path.toString().endsWith(".yml") && !path.toString().contains("MoreBees")).toList()) {
                items.append(Files.readString(file)).append('\n');
            }
        }
        return items.toString();
    }

    private static Object definition(Path file) throws IOException {
        Map<String, Object> read = new Yaml().load(Files.readString(file));
        return read.get("model");
    }

    /** Checks the models of a tool: each one has its images, and one color for each of its bees. */
    private static void assertLook(Object node) throws IOException {
        Map<?, ?> look = (Map<?, ?>) node;
        if (look.get("type").equals("minecraft:condition")) {
            assertLook(look.get("on_true"));
            assertLook(look.get("on_false"));
            return;
        }
        Path assets = TOOL_PACK.resolve("assets/morebees");
        Map<String, Object> model = new Yaml().load(Files.readString(assets.resolve("models").resolve(path(look.get("model")) + ".json")));
        Map<?, ?> textures = (Map<?, ?>) model.get("textures");
        for (Object texture : textures.values()) {
            BufferedImage image = ImageIO.read(assets.resolve("textures").resolve(path(texture) + ".png").toFile());
            assertEquals(16, image.getWidth(), texture.toString());
            assertEquals(16, image.getHeight(), texture.toString());
        }
        List<?> tints = look.get("tints") instanceof List<?> list ? list : List.of();
        assertEquals(textures.values().stream().filter(texture -> texture.toString().matches(".*_bee(_\\d)?")).count(), tints.size(), look.toString());
    }

    /** CraftEngine writes the same definition with {@code path}, or with the model alone. */
    private static Object craftEngineLook(Object node) {
        if (node instanceof String model) {
            return Map.of("type", "minecraft:model", "model", model);
        }
        Map<Object, Object> look = new HashMap<>((Map<?, ?>) node);
        look.computeIfPresent("on_true", (key, model) -> craftEngineLook(model));
        look.computeIfPresent("on_false", (key, model) -> craftEngineLook(model));
        if (look.containsKey("path")) {
            look.put("model", look.remove("path"));
        }
        return look;
    }

    private static void assertCopiedInEveryPack(Path assets, Path folder) throws IOException {
        List<Path> files;
        try (Stream<Path> walk = Files.walk(folder)) {
            files = walk.filter(Files::isRegularFile).map(assets::relativize).toList();
        }
        assertFalse(files.isEmpty());
        for (Path pack : PACK_ASSETS.values()) {
            for (Path file : files) {
                Path copy = pack.resolveSibling(file);
                assertEquals(-1, Files.mismatch(assets.resolve(file), copy), copy.toString());
            }
        }
    }

    private static String path(Object id) {
        return id.toString().substring("morebees:".length());
    }

    private static String menu(String machine) {
        Matcher menu = MENU.matcher(machine);
        assertTrue(menu.find());
        return menu.group();
    }

    private static String withoutMenu(String machine) {
        return MENU.matcher(machine).replaceFirst("");
    }

    private static List<String> layout(String machine) {
        Map<String, Object> file = new Yaml().load(machine);
        return (List<String>) ((Map<?, ?>) file.get("menu")).get("layout");
    }

    private static long count(List<String> rows, String letter) {
        return String.join("", rows).chars().filter(slot -> slot == letter.charAt(0)).count();
    }

    @Test
    void theValuesOfACentrifugeRuleAreOptionalAndChecked() {
        assertEquals(new CentrifugeSettings.BeeRule("iron-bee", 1, 1, List.of()), rule("bee: iron-bee"));
        assertEquals(new CentrifugeSettings.BeeRule("iron-bee", 0.5, 2, List.of()), rule("{bee: iron-bee, chance: 0.5, time: 2.0}"));
        assertThrows(StructuraException.class, () -> rule("{bee: iron-bee, chance: 20}"));
        assertThrows(StructuraException.class, () -> rule("{bee: iron-bee, chance: .nan}"));
        assertThrows(StructuraException.class, () -> rule("{bee: iron-bee, time: 0}"));
    }

    @Test
    void aBeeCanHaveItsOwnByProducts() {
        CentrifugeSettings.BeeRule rule = rule("""
                bee: iron-bee
                by-products:
                  - item: {material: IRON_NUGGET}
                  - item: {material: HONEY_BOTTLE}
                    chance: 0.5
                    consumes: bottle
                """);

        assertEquals(List.of("IRON_NUGGET", "HONEY_BOTTLE"), rule.byProducts().stream().map(product -> product.item().material()).toList());
        assertEquals(List.of(1.0, 0.5), rule.byProducts().stream().map(CentrifugeSettings.ByProduct::chance).toList());
        assertEquals("bottle", rule.byProducts().get(1).consumes());
        assertThrows(StructuraException.class, () -> rule("{bee: iron-bee, by-products: [{item: {material: IRON_NUGGET}, chance: 2}]}"));
    }

    private static CentrifugeSettings.BeeRule rule(String yaml) {
        return Structura.parse(yaml, CentrifugeSettings.BeeRule.class);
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

    private static String resource(String name) throws IOException {
        try (InputStream stream = BundledConfigurationTest.class.getResourceAsStream(name)) {
            assertNotNull(stream, "missing resource: " + name);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static Map<String, Object> yaml(String resource) throws IOException {
        try (InputStream stream = BundledConfigurationTest.class.getResourceAsStream(resource)) {
            assertNotNull(stream, "missing resource: " + resource);
            return new Yaml().load(stream);
        }
    }
}
