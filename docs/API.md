# MoreBees API Documentation

Developer documentation for integrating with the MoreBees plugin API.

## Table of Contents

- [Getting Started](#getting-started)
- [Core API](#core-api)
- [Manager System](#manager-system)
- [Data Models](#data-models)
- [Configuration System](#configuration-system)
- [Serialization](#serialization)
- [Events](#events)
- [Hook System](#hook-system)
- [Utilities](#utilities)
- [Examples](#examples)

## Getting Started

### plugin.yml

Declare MoreBees as a dependency:

```yaml
name: YourPlugin
version: 1.0.0
depend: [MoreBees]
api-version: '1.21.4'
```

### Gradle

The API is on Maven Central from version 1.4.0:

```kotlin
repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:1.21.4-R0.1-SNAPSHOT")
    compileOnly("dev.traqueur.morebees:api:1.4.0")
}
```

Use `compileOnly` and do not shade it: MoreBees provides these classes at runtime.

To try a version that is not released, run `./gradlew :api:publishToMavenLocal` in the MoreBees repository and add `mavenLocal()` to your repositories.

### Basic Usage

```java
import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.managers.BeeManager;

public class YourPlugin extends JavaPlugin {
    private BeePlugin moreBeesAPI;
    private BeeManager beeManager;

    @Override
    public void onEnable() {
        // Get MoreBees API instance
        moreBeesAPI = JavaPlugin.getPlugin(BeePlugin.class);

        // Get manager
        beeManager = moreBeesAPI.getManager(BeeManager.class);

        getLogger().info("MoreBees API initialized!");
    }
}
```

## Core API

### BeePlugin

Abstract base class providing access to all MoreBees functionality.

**Location:** `fr.traqueur.morebees.api.BeePlugin`

#### Methods

```java
// Get plugin instance
BeePlugin plugin = JavaPlugin.getPlugin(BeePlugin.class);

// Access managers
<T extends Manager> T getManager(Class<T> managerClass)

// Access configuration
<T extends Settings> T getSettings(Class<T> settingsClass)

// Get command manager
CommandManager<CommandSender> getCommandManager()

// Get recipes API
RecipesAPI getRecipesAPI()

// Get the loader of the recipe files
RecipeLoader getRecipeLoader()

// Register manager (for advanced use)
<I extends Manager, T extends I> void registerManager(Class<I> inter, T instance)

// Register event listener
void registerListener(Listener listener)
```

#### Example

```java
BeePlugin api = JavaPlugin.getPlugin(BeePlugin.class);
BeeManager beeManager = api.getManager(BeeManager.class);
GlobalSettings settings = api.getSettings(GlobalSettings.class);
```

### Manager Interface

Base interface for all manager types.

**Location:** `fr.traqueur.morebees.api.Manager`

```java
public interface Manager {
    default BeePlugin getPlugin() { ... }
}
```

All managers implement this interface and provide access to the BeePlugin instance.

## Manager System

MoreBees uses a manager-based architecture for different functional domains.

### BeeManager

Manages bee entities, spawning, breeding, and mutations.

**Location:** `fr.traqueur.morebees.api.managers.BeeManager`

#### Methods

##### Bee Type Retrieval

```java
// Get bee type from spawn egg
Optional<BeeType> getBeeTypeFromEgg(ItemStack itemStack)

// Get bee type from entity
Optional<BeeType> getBeeTypeFromEntity(LivingEntity entity)
```

**Example:**
```java
BeeManager beeManager = api.getManager(BeeManager.class);

// Check spawn egg
ItemStack egg = player.getInventory().getItemInMainHand();
Optional<BeeType> type = beeManager.getBeeTypeFromEgg(egg);
if (type.isPresent()) {
    player.sendMessage("This is a " + type.get().displayName() + " egg!");
}

// Check entity
if (entity instanceof Bee bee) {
    Optional<BeeType> beeType = beeManager.getBeeTypeFromEntity(bee);
    beeType.ifPresent(found -> {
        System.out.println("Found " + found.type() + " bee");
    });
}
```

##### Bee Spawning

```java
boolean spawnBee(
    Location location,
    BeeType beeType,
    CreatureSpawnEvent.SpawnReason reason,
    boolean baby,
    boolean nectar
)
```

**Parameters:**
- `location` - Where to spawn the bee
- `beeType` - Type of bee to spawn
- `reason` - Spawn reason (for events)
- `baby` - `true` for baby bee, `false` for adult
- `nectar` - `true` if bee should have nectar

**Returns:** `true` if the bee is in the world, `false` if the server or another plugin refused the spawn.

**Example:**
```java
// Spawn adult redstone bee with nectar
GlobalSettings settings = api.getSettings(GlobalSettings.class);
Optional<BeeType> beeType = settings.getBeeType("redstone-bee");

beeType.ifPresent(type -> {
    beeManager.spawnBee(
        player.getLocation(),
        type,
        CreatureSpawnEvent.SpawnReason.CUSTOM,
        false,  // adult
        true    // has nectar
    );
});
```

##### Bee Modification

```java
void patchBee(Bee bee, BeeType beeType)
```

**Description:** Applies BeeType properties to an existing bee entity.

**What it does:**
- Sets bee type in persistent data
- Applies custom name or model. A name given by a player, a command or another plugin is kept
- Updates AI goals (food, pollination)

With an [unknown type](#unknown-types), the bee keeps its name and its model and gets the goals of a normal bee.

```java
void patchBees()
```

**Description:** Patches every loaded bee again with its own type. `/morebees reload` calls it.

**Example:**
```java
// Transform vanilla bee to custom type
if (entity instanceof Bee bee) {
    Optional<BeeType> type = settings.getBeeType("diamond-bee");
    type.ifPresent(beeType -> {
        beeManager.patchBee(bee, beeType);
    });
}
```

##### Breeding

```java
BeeType computeChildType(BeeType mother, BeeType father, Location location)
```

**Description:** Calculate offspring bee type based on breeding rules. The location is used for their conditions.

**Returns:**
- Configured child type (if breed rule matches and succeeds)
- Random parent type (fallback)
- Never an unknown type: the type of the other parent, or `BeeType.NORMAL`

**Example:**
```java
GlobalSettings settings = api.getSettings(GlobalSettings.class);
BeeType mother = settings.getBeeType("redstone-bee").orElseThrow();
BeeType father = settings.getBeeType("diamond-bee").orElseThrow();
BeeType child = beeManager.computeChildType(mother, father, player.getLocation());

// Might return emerald-bee (if configured) or one of the parents
System.out.println("Child type: " + child.type());
```

##### Feeding

```java
boolean canFeed(Bee bee)
void feed(Player player, Bee bee)
```

**Description:** Handle bee feeding mechanics. `canFeed` tells whether `feed` would do something now: check it, and the food with `beeType.isFood(item)`, before you take an item.

**Effect:**
- If adult, can breed and is not already in love: Enter love mode
- If baby: Accelerate growth

**Example:**
```java
@EventHandler
public void onBeeInteract(PlayerInteractEntityEvent event) {
    if (event.getRightClicked() instanceof Bee bee) {
        beeManager.feed(event.getPlayer(), bee);
    }
}
```

##### Mutation

```java
void mutate(Bee bee, Mutation mutation, Location location)
```

**Description:** Trigger bee mutation, whatever its chance and its conditions.

**Effect:**
- Remove nectar from bee
- Destroy block at location
- Drop mutation result egg

Nothing happens if the child type is not in `config.yml`, if the block contains items, or if another plugin cancels the `BeeMutateEvent` or the `EntityChangeBlockEvent` called for the bee.

`BeeMutateEvent` gives the bee, the mutation and the block. Cancel it to keep the block and the nectar:

```java
@EventHandler(ignoreCancelled = true)
public void onMutate(BeeMutateEvent event) {
    if (event.getBlock().getWorld().getName().equals("spawn")) {
        event.setCancelled(true);
    }
}
```

The bee tries again after 5 seconds, so the event can be called several times for the same block.

**Example:**
```java
BreedSettings breedSettings = api.getSettings(BreedSettings.class);
beeManager.getBeeTypeFromEntity(bee).ifPresent(beeType -> {
    Block block = location.getBlock();
    breedSettings.getMutation(beeType, block).ifPresent(mutation -> {
        beeManager.mutate(bee, mutation, location);
    });
});
```

##### Recipe Registration

```java
void registerRecipes()
```

**Description:** Registers all crafting recipes for bee products.

**Note:** Called automatically on plugin enable. Useful for dynamic recipe updates.

---

### BeehiveManager

Manages beehive data storage and upgrades.

**Location:** `fr.traqueur.morebees.api.managers.BeehiveManager`

#### Methods

##### Data Retrieval

```java
// Load beehive data from block
Optional<Beehive> getBeehiveFromBlock(BlockState blockState)

// Load beehive data from item
Optional<Beehive> getBeehiveFromItem(ItemStack itemStack)
```

**Example:**
```java
BeehiveManager beehiveManager = api.getManager(BeehiveManager.class);

// From placed beehive
Block block = player.getTargetBlock(null, 5);
if (block.getState() instanceof org.bukkit.block.Beehive) {
    Optional<Beehive> beehive = beehiveManager.getBeehiveFromBlock(block.getState());
    beehive.ifPresent(hive -> {
        player.sendMessage("Honey count: " + hive.getHoneyCombCounts());
    });
}

// From item in inventory
ItemStack item = player.getInventory().getItemInMainHand();
Optional<Beehive> itemHive = beehiveManager.getBeehiveFromItem(item);
```

##### Data Persistence

```java
void saveBeehiveToBlock(Block block, Beehive beehive)
```

**Description:** Save beehive data to block's persistent data.

**Example:**
```java
beehiveManager.getBeehiveFromBlock(block.getState()).ifPresent(hive -> {
    // Modify data
    hive.addHoney(beeType, 5);

    // Save back to block
    beehiveManager.saveBeehiveToBlock(block, hive);
});
```

##### Data Modification

```java
void editBeehive(Block block, Consumer<Beehive> consumer)
```

**Description:** Load, modify, and save beehive data in one call.

**Example:**
```java
// Edit and save
beehiveManager.editBeehive(block, beehive -> {
    beehive.addHoney(beeType, 1);
    beehive.setUpgrade(upgrade);
});
```

---

### ToolsManager

Manages bee capture tools (Jar and Box).

**Location:** `fr.traqueur.morebees.api.managers.ToolsManager`

#### Methods

##### Tool Identification

```java
Optional<Tool> getTool(ItemStack itemStack)
```

**Returns:** `Tool.BEE_JAR` or `Tool.BEE_BOX` if item is a tool.

**Example:**
```java
ToolsManager toolsManager = api.getManager(ToolsManager.class);

ItemStack item = player.getInventory().getItemInMainHand();
Optional<Tool> tool = toolsManager.getTool(item);

tool.ifPresent(t -> {
    player.sendMessage("Holding a " + t.name());
});
```

##### Capacity Check

```java
boolean isFull(ItemStack tool)
```

**Returns:** `true` if the tool cannot hold more bees, or if the item is not a tool.

**Example:**
```java
if (toolsManager.isFull(item)) {
    player.sendMessage("Tool is full!");
    return;
}
```

##### Bee Data Conversion

```java
BeeData toData(Bee bee, BeeType beeType)
```

**Description:** Convert bee entity to storable BeeData.

**Example:**
```java
BeeData data = toolsManager.toData(bee, beeType);
System.out.println("Bee is " + (data.isAdult() ? "adult" : "baby"));
System.out.println("Has nectar: " + data.hasNectar());
```

##### Bee Capture

```java
void catchBee(ItemStack tool, Bee bee, BeeType beeType)
```

**Description:** Store bee in tool and remove bee entity.

**Example:**
```java
@EventHandler
public void onBeeClick(PlayerInteractEntityEvent event) {
    if (event.getRightClicked() instanceof Bee bee) {
        ItemStack tool = event.getPlayer().getInventory().getItemInMainHand();

        Optional<Tool> toolType = toolsManager.getTool(tool);
        if (toolType.isPresent() && !toolsManager.isFull(tool)) {
            Optional<BeeType> beeType = beeManager.getBeeTypeFromEntity(bee);
            beeType.ifPresent(type -> {
                toolsManager.catchBee(tool, bee, type);
                event.getPlayer().sendMessage("Caught bee!");
            });
        }
    }
}
```

##### Bee Release

```java
List<BeeData> releaseBee(ItemStack tool, boolean all)
```

**Description:** Remove bee(s) from the tool and return them. It does **not** spawn them: use `BeeManager#spawnBee`.

**Parameters:**
- `tool` - The tool item
- `all` - `true` to take all, `false` for one

**Example:**
```java
// Take one bee out of the tool and spawn it. Work on a copy to keep the bee if the spawn is refused
ItemStack afterRelease = item.clone();
for (BeeData data : toolsManager.releaseBee(afterRelease, false)) {
    if (beeManager.spawnBee(player.getLocation(), data.type(),
            CreatureSpawnEvent.SpawnReason.CUSTOM, !data.isAdult(), data.hasNectar())) {
        item.setItemMeta(afterRelease.getItemMeta());
    }
}
```

---

### UpgradesManager

Manages beehive upgrades and visual displays.

**Location:** `fr.traqueur.morebees.api.managers.UpgradesManager`

#### Methods

##### Upgrade Identification

```java
Optional<Upgrade> getUpgradeFromItem(ItemStack itemStack)
```

**Example:**
```java
UpgradesManager upgradesManager = api.getManager(UpgradesManager.class);

ItemStack item = player.getInventory().getItemInMainHand();
Optional<Upgrade> upgrade = upgradesManager.getUpgradeFromItem(item);

upgrade.ifPresent(u -> {
    player.sendMessage("Max bees: " + u.maxBees());
    player.sendMessage("Multiplier: " + u.productionMultiplier() + "x");
});
```

##### Display Management

```java
// Create the upgrade display on the front of the hive
ItemDisplay createUpgradeDisplay(Block beehiveBlock, Upgrade upgrade)

// Remove display entity
void removeUpgradeDisplay(UUID displayId)
```

**Example:**
```java
// Apply upgrade with display
beehiveManager.editBeehive(block, beehive -> {
    beehive.setUpgrade(upgrade);
    ItemDisplay display = upgradesManager.createUpgradeDisplay(block, upgrade);
    beehive.setUpgradeId(display == null ? null : display.getUniqueId());
});

// Remove upgrade display
beehiveManager.getBeehiveFromBlock(block.getState())
    .ifPresent(hive -> upgradesManager.removeUpgradeDisplay(hive.getUpgradeId()));
```

##### Beehive Loading

```java
// Keep exactly one icon on this hive
void loadBeehive(org.bukkit.block.Beehive beehiveState, Stream<Entity> nearbyEntities)

// Do it for every hive whose icon can be in this chunk
void loadBeehives(Chunk chunk)

// Do it for every hive of the loaded chunks
void loadBeehives()
```

**Description:** Check the upgrade icons: create the missing one, remove the extra ones, turn it like the hive. The icon of an unknown upgrade is left as it is.

**Note:** Called automatically by the plugin.

## Data Models

### BeeType

Immutable record defining bee variant properties.

**Location:** `fr.traqueur.morebees.api.models.BeeType`

```java
public record BeeType(
    String type,
    Integer modelId,
    String displayName,
    List<String> foods,
    List<String> flowers,
    Product product,
    String model
) {
    public static final BeeType NORMAL = ...;

    // Methods
    boolean isUnknown();
    ItemStack egg();
    ItemStack productItem();
    ItemStack honey(int amount, boolean block);
    boolean isFood(ItemStack item);
    boolean isFlower(Block block);
}
```

#### Fields

- `type` - Unique identifier (e.g., "redstone-bee")
- `modelId` - CustomModelData for spawn egg
- `displayName` - MiniMessage formatted name
- `foods` - List of food material/item IDs
- `flowers` - List of flower material/block IDs
- `product` - Honey and additional products
- `model` - ModelEngine model ID

#### Methods

```java
BeeType beeType = api.getSettings(GlobalSettings.class)
    .getBeeType("redstone-bee").orElseThrow();

// Generate spawn egg
ItemStack egg = beeType.egg();

// Get product item
ItemStack product = beeType.productItem();

// Get honey (single or block)
ItemStack honey = beeType.honey(1, false);  // 1 honeycomb
ItemStack honeyBlock = beeType.honey(1, true);   // 1 honey block

// Check if item is food
boolean canEat = beeType.isFood(itemStack);

// Check if block is flower
boolean canPollinate = beeType.isFlower(block);
```

#### Unknown Types

The saved data can hold a type that is no longer in `config.yml`. You then get a `BeeType` that only has its id, and `isUnknown()` returns `true`. Saving it again keeps the id. It has no product: `honey()` and `productItem()` throw an `IllegalStateException`.

```java
beeManager.getBeeTypeFromEntity(bee)
    .filter(type -> !type.isUnknown())
    .ifPresent(type -> player.getInventory().addItem(type.honey(1, false)));
```

#### Product Record

```java
public record Product(
    ItemStackWrapper honey,
    ItemStackWrapper honeyBlock,
    ItemStackWrapper additional
) {}
```

---

### BeeData

Interface representing storable bee state.

**Location:** `fr.traqueur.morebees.api.models.BeeData`

```java
public interface BeeData {
    BeeType type();
    boolean hasNectar();
    boolean isAdult();
}
```

**Usage:**
```java
BeeData data = toolsManager.toData(bee, beeType);

String ageStatus = data.isAdult() ? "Adult" : "Baby";
String nectarStatus = data.hasNectar() ? "Has Nectar" : "No Nectar";
System.out.println(data.type().displayName() + " - " + ageStatus + ", " + nectarStatus);
```

---

### Beehive

Interface representing beehive state.

**Location:** `fr.traqueur.morebees.api.models.Beehive`

```java
public interface Beehive {
    // Upgrade management
    Upgrade getUpgrade(); // Upgrade.NONE if not upgraded
    void setUpgrade(Upgrade upgrade);

    // Display entity ID, can be null
    UUID getUpgradeId();
    void setUpgradeId(UUID id);

    // Honey tracking
    Map<BeeType, Integer> getHoneyCombCounts();
    int getHoneyCombCount(BeeType beeType);
    void addHoney(BeeType beeType, int amount);
    void removeHoney(BeeType beeType, int amount);
    // Empties the combs of known types and returns them, as a harvest does (drops nothing)
    Map<BeeType, Integer> takeKnownHoney();

    // Item patching: returns a patched copy
    ItemStack patch(ItemStack beehiveItem);
}
```

**Example:**
```java
beehiveManager.getBeehiveFromBlock(block.getState()).ifPresent(beehive -> {
    // Check upgrade
    Upgrade upgrade = beehive.getUpgrade();
    if (!upgrade.equals(Upgrade.NONE)) {
        System.out.println("Upgrade: " + upgrade.id());
    }

    // Manage honey
    int honeyCount = beehive.getHoneyCombCount(beeType);
    beehive.addHoney(beeType, 5);

    // Apply to item
    ItemStack item = beehive.patch(new ItemStack(Material.BEEHIVE));
});
```

---

### Breed

Record defining breeding outcome.

**Location:** `fr.traqueur.morebees.api.models.Breed`

```java
public record Breed(
    List<String> parents,
    String child,
    double chance,
    Conditions conditions
) {}
```

**Example:**
```java
BreedSettings settings = api.getSettings(BreedSettings.class);

for (Breed breed : settings.breeds()) {
    System.out.println(breed.parents() + " -> " + breed.child() +
                      " (" + (breed.chance() * 100) + "%)");
}
```

---

### Mutation

Record defining block-triggered mutation.

**Location:** `fr.traqueur.morebees.api.models.Mutation`

```java
public record Mutation(
    String parent,
    String child,
    List<String> blocks,
    double chance,
    Conditions conditions
) {
    boolean canMutate(Block block);
}
```

**Example:**
```java
BreedSettings settings = api.getSettings(BreedSettings.class);

for (Mutation mutation : settings.mutations()) {
    if (mutation.canMutate(block)) {
        System.out.println("This block triggers: " +
                          mutation.parent() + " -> " + mutation.child());
    }
}
```

---

### Conditions

Record defining where and when a breed or a mutation can happen. `weather` and `time` are `null` when they do not matter.

**Location:** `fr.traqueur.morebees.api.models.Conditions`

```java
public record Conditions(
    List<String> biomes,
    Weather weather,   // CLEAR, RAIN, THUNDER
    Time time          // DAY, NIGHT
) {
    boolean test(Location location);
    List<String> unknownBiomes();
}
```

---

### Tool

Enum defining bee capture tools.

**Location:** `fr.traqueur.morebees.api.models.Tool`

```java
public enum Tool {
    BEE_JAR,
    BEE_BOX;

    int maxBees();
    ItemStack itemStack(List<BeeData> bees);
    List<Component> lore(List<BeeData> bees);
}
```

**Example:**
```java
Tool tool = Tool.BEE_JAR;

int capacity = tool.maxBees();  // 1
ItemStack item = tool.itemStack(Collections.emptyList());
```

---

### Upgrade

Record defining beehive upgrade.

**Location:** `fr.traqueur.morebees.api.models.Upgrade`

```java
public record Upgrade(
    String id,
    ItemStackWrapper item,
    int maxBees,
    double productionMultiplier,
    boolean produceBlocks
) {
    public static final Upgrade NONE = ...;

    boolean isUnknown();
    Formatter[] formatters(); // %max-bees%, %production-multiplier%, %produce-blocks%
    ItemStack build();
}
```

**Example:**
```java
UpgradeSettings settings = api.getSettings(UpgradeSettings.class);

settings.getUpgrade("level-1").ifPresent(upgrade -> {
    System.out.println("Max bees: " + upgrade.maxBees());
    System.out.println("Multiplier: " + upgrade.productionMultiplier());
    System.out.println("Produces blocks: " + upgrade.produceBlocks());

    ItemStack item = upgrade.build();
});
```

`isUnknown()` returns `true` for the upgrade of a hive or an item that is no longer in `upgrades.yml`. It keeps its id and has no effect. It has no item: `build()` throws an `IllegalStateException`. Do not replace it in a hive, the player would lose it.

## Configuration System

### Settings Interface

Marker interface for all configuration classes.

**Location:** `fr.traqueur.morebees.api.settings.Settings`

All settings classes implement this interface and extend `Loadable` from Structura.

### GlobalSettings

Main plugin configuration.

**Location:** `fr.traqueur.morebees.api.settings.GlobalSettings`

```java
public record GlobalSettings(
    boolean debug,
    String flyAnimation,
    List<BeeType> bees,
    ItemStackWrapper beeBox,
    int beeBoxSize,
    ItemStackWrapper beeJar,
    List<String> beehiveLore
) implements Settings {
    Optional<BeeType> getBeeType(String type);
    boolean contains(String... type);
}
```

**Example:**
```java
GlobalSettings settings = api.getSettings(GlobalSettings.class);

// Get bee type
Optional<BeeType> beeType = settings.getBeeType("redstone-bee");

// Check if types exist
if (settings.contains("redstone-bee", "diamond-bee")) {
    System.out.println("Both types exist!");
}

// Get all bees
List<BeeType> allBees = settings.bees();

// Tool settings
int boxSize = settings.beeBoxSize();
ItemStack jar = settings.beeJar().build();
```

### BreedSettings

Breeding and mutation configuration.

**Location:** `fr.traqueur.morebees.api.settings.BreedSettings`

```java
public record BreedSettings(
    List<Breed> breeds,
    List<Mutation> mutations
) implements Settings {
    Optional<Mutation> getMutation(BeeType beeType, Block block);
    boolean canMutate(BeeType beeType);
}
```

**Example:**
```java
BreedSettings settings = api.getSettings(BreedSettings.class);

// Get all breeds
List<Breed> breeds = settings.breeds();

// Check for mutation
Optional<Mutation> mutation = settings.getMutation(beeType, block);
mutation.ifPresent(m -> {
    System.out.println("Mutation to: " + m.child());
});
```

### UpgradeSettings

Upgrade definitions.

**Location:** `fr.traqueur.morebees.api.settings.UpgradeSettings`

```java
public record UpgradeSettings(
    List<Upgrade> upgrades
) implements Settings {
    Optional<Upgrade> getUpgrade(String id);
}
```

**Example:**
```java
UpgradeSettings settings = api.getSettings(UpgradeSettings.class);

// Get specific upgrade
Optional<Upgrade> upgrade = settings.getUpgrade("level-1");

// Get all upgrades
List<Upgrade> allUpgrades = settings.upgrades();
```

## Serialization

### Keys Enum

Enum of persistent data keys for NBT storage.

**Location:** `fr.traqueur.morebees.api.serialization.Keys`

```java
public enum Keys {
    BEE_TYPE,
    BEEHIVE,
    TOOL_ID,
    BEES,
    UPGRADE_ID;
    // plus MAX_BEES and INTERNAL_* keys used by the plugin

    <T> Optional<T> get(PersistentDataContainer container, PersistentDataType<?,T> type);
    <T> T get(PersistentDataContainer container, PersistentDataType<?,T> type, T def);
    <T> void set(PersistentDataContainer container, PersistentDataType<?,T> type, T value);
}
```

**Example:**
```java
import fr.traqueur.morebees.api.serialization.Keys;
import fr.traqueur.morebees.api.serialization.datas.BeeTypeDataType;

PersistentDataContainer pdc = entity.getPersistentDataContainer();

// Set bee type
Keys.BEE_TYPE.set(pdc, BeeTypeDataType.INSTANCE, beeType);

// Get bee type with default
BeeType type = Keys.BEE_TYPE.get(pdc, BeeTypeDataType.INSTANCE, BeeType.NORMAL);

// Get bee type as Optional
Optional<BeeType> optType = Keys.BEE_TYPE.get(pdc, BeeTypeDataType.INSTANCE);
```

### Data Type Classes

Custom `PersistentDataType` implementations for complex objects.

**Location:** `fr.traqueur.morebees.api.serialization.datas.*`

Available data types:
- `BeeTypeDataType.INSTANCE` - Serialize BeeType
- `BeeDataDataType.INSTANCE` - Serialize BeeData
- `BeehiveDataType.INSTANCE` - Serialize Beehive
- `ToolDataType.INSTANCE` - Serialize Tool enum
- `UpgradeDataType.INSTANCE` - Serialize Upgrade

**Example:**
```java
import fr.traqueur.morebees.api.serialization.datas.*;

// Store bee type in item
ItemMeta meta = item.getItemMeta();
PersistentDataContainer pdc = meta.getPersistentDataContainer();
Keys.BEE_TYPE.set(pdc, BeeTypeDataType.INSTANCE, beeType);
item.setItemMeta(meta);

// Retrieve bee type
BeeType type = Keys.BEE_TYPE.get(pdc, BeeTypeDataType.INSTANCE, BeeType.NORMAL);
```

## Events

All the events are in `fr.traqueur.morebees.api.events` and can be cancelled.

| Event | Called when | If it is cancelled |
|-------|-------------|--------------------|
| `BeeMutateEvent` | a bee is about to mutate over a block | the block and the nectar stay |
| `BeeBreedEvent` | two bees have a child. `setChildType` changes its type | there is no child |
| `BeehiveHarvestEvent` | a player or a dispenser shears a full hive. `getDrops` can be changed | the hive keeps its honey |
| `BeeCatchEvent` | a player catches a bee with a jar or a box | the bee stays in the world |
| `BeeReleaseEvent` | a player releases a bee, once for each bee | the bee stays in the tool |

`BeeCatchEvent` and `BeeReleaseEvent` are not called when a plugin uses `ToolsManager` itself.

**Example:** twice as many honeycombs in one world.

```java
@EventHandler(ignoreCancelled = true)
public void onHarvest(BeehiveHarvestEvent event) {
    if (event.getBlock().getWorld().getName().equals("event")) {
        event.getDrops().replaceAll((beeType, amount) -> amount * 2);
    }
}
```

---

## Hook System

Extend MoreBees with custom integrations.

### Hook Interface

Base interface for plugin hooks.

**Location:** `fr.traqueur.morebees.api.hooks.Hook`

```java
public interface Hook {
    void onEnable(BeePlugin plugin);

    static <T extends Hook> Set<T> getByClass(Class<T> clazz);
    static void register(Hook hook); // adds the hook and calls onEnable
}
```

**Example:**
```java
public class MyCustomHook implements Hook {
    @Override
    public void onEnable(BeePlugin plugin) {
        plugin.getLogger().info("MyCustomHook enabled!");
    }
}

// Register the hook, in your plugin's onEnable()
// Hook.register(new MyCustomHook());
```

### ItemProviderHook

Interface for custom item system integration.

**Location:** `fr.traqueur.morebees.api.hooks.ItemProviderHook`

```java
public interface ItemProviderHook extends Hook {
    String getItemName(ItemStack item);
    String getBlockName(Block block);
    default boolean removeBlock(Block block); // used by mutations, sets air by default
    ItemStack getItemFromId(String id);
}
```

**Example:**
```java
public class MyItemsHook implements ItemProviderHook {
    @Override
    public void onEnable(BeePlugin plugin) {
        // Initialize integration
    }

    @Override
    public String getItemName(ItemStack item) {
        // Return custom item ID or null
        return MyItemsAPI.getItemId(item);
    }

    @Override
    public String getBlockName(Block block) {
        // Return custom block ID or null
        return MyItemsAPI.getBlockId(block);
    }

    @Override
    public ItemStack getItemFromId(String id) {
        // Create ItemStack from ID or null
        return MyItemsAPI.createItem(id);
    }
}
```

## Utilities

### Formatter

Dynamic text replacement system.

**Location:** `fr.traqueur.morebees.api.util.Formatter`

Patterns are written without the `%` signs.

```java
import fr.traqueur.morebees.api.util.Formatter;

// Format text: replaces %player%
String result = Formatter.format("Hello %player%!",
    Formatter.all("player", player.getName())
);

// Multiple patterns
String text = Formatter.format(
    "Bee: %type%, Count: %count%",
    Formatter.all("type", beeType.displayName(), "count", count)
);

// Lazy value
Formatter lazy = Formatter.format("time", plugin -> String.valueOf(System.currentTimeMillis()));
String time = Formatter.format("Time: %time%", new Formatter[]{lazy});
```

### MiniMessageHelper

Convert MiniMessage strings to Adventure components.

**Location:** `fr.traqueur.morebees.api.util.MiniMessageHelper`

```java
import net.kyori.adventure.text.Component;

Component component = MiniMessageHelper.parse("<red>Hello <bold>World</bold>!");
player.sendMessage(component);
```

## Examples

### Example 1: Custom Bee Spawner

```java
public class CustomBeeSpawner extends JavaPlugin implements Listener {
    private BeePlugin moreBeesAPI;
    private BeeManager beeManager;

    @Override
    public void onEnable() {
        moreBeesAPI = JavaPlugin.getPlugin(BeePlugin.class);
        beeManager = moreBeesAPI.getManager(BeeManager.class);

        Bukkit.getPluginManager().registerEvents(this, this);
    }

    @EventHandler
    public void onSpawnerActivate(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (block != null && block.getType() == Material.SPAWNER) {
            Player player = event.getPlayer();

            // Spawn custom bee
            GlobalSettings settings = moreBeesAPI.getSettings(GlobalSettings.class);
            settings.getBeeType("redstone-bee").ifPresent(beeType -> {
                Location loc = block.getLocation().add(0.5, 1, 0.5);
                beeManager.spawnBee(loc, beeType,
                    CreatureSpawnEvent.SpawnReason.SPAWNER, false, false);
                player.sendMessage("Spawned " + beeType.displayName());
            });
        }
    }
}
```

### Example 2: Bee Statistics Tracker

```java
public class BeeStatTracker extends JavaPlugin implements Listener {
    private BeeManager beeManager;
    private Map<BeeType, Integer> beeStats = new HashMap<>();

    @Override
    public void onEnable() {
        BeePlugin api = JavaPlugin.getPlugin(BeePlugin.class);
        beeManager = api.getManager(BeeManager.class);

        Bukkit.getPluginManager().registerEvents(this, this);
    }

    @EventHandler(priority = EventPriority.MONITOR) // after MoreBees set the type
    public void onBeeBreed(EntityBreedEvent event) {
        if (event.getEntity() instanceof Bee baby) {
            Optional<BeeType> type = beeManager.getBeeTypeFromEntity(baby);
            type.ifPresent(beeType -> {
                beeStats.merge(beeType, 1, Integer::sum);
                getLogger().info("Bred: " + beeType.type() +
                               " (Total: " + beeStats.get(beeType) + ")");
            });
        }
    }

    public void printStats() {
        beeStats.forEach((type, count) -> {
            getLogger().info(type.displayName() + ": " + count + " bees");
        });
    }
}
```

### Example 3: Custom Beehive GUI

```java
public class BeehiveGUI extends JavaPlugin implements Listener {
    private BeehiveManager beehiveManager;

    @Override
    public void onEnable() {
        BeePlugin api = JavaPlugin.getPlugin(BeePlugin.class);
        beehiveManager = api.getManager(BeehiveManager.class);

        Bukkit.getPluginManager().registerEvents(this, this);
    }

    @EventHandler
    public void onBeehiveClick(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (block != null && block.getType() == Material.BEEHIVE) {
            event.setCancelled(true);
            openBeehiveGUI(event.getPlayer(), block);
        }
    }

    private void openBeehiveGUI(Player player, Block block) {
        beehiveManager.getBeehiveFromBlock(block.getState()).ifPresent(beehive -> {
            Inventory gui = Bukkit.createInventory(null, 27, "Beehive Stats");

            // Show upgrade
            Upgrade upgrade = beehive.getUpgrade();
            if (!upgrade.equals(Upgrade.NONE)) {
                gui.setItem(13, upgrade.build());
            }

            // Show honey counts
            Map<BeeType, Integer> honeyCounts = beehive.getHoneyCombCounts();
            int slot = 0;
            for (Map.Entry<BeeType, Integer> entry : honeyCounts.entrySet()) {
                ItemStack honey = entry.getKey().honey(entry.getValue(), false);
                gui.setItem(slot++, honey);
            }

            player.openInventory(gui);
        });
    }
}
```

### Example 4: Bee Migration System

```java
public class BeeMigration extends JavaPlugin {
    private BeeManager beeManager;

    @Override
    public void onEnable() {
        BeePlugin api = JavaPlugin.getPlugin(BeePlugin.class);
        beeManager = api.getManager(BeeManager.class);

        // Start migration task
        Bukkit.getScheduler().runTaskTimer(this, this::migrateBees, 20L * 60, 20L * 300);
    }

    private void migrateBees() {
        for (World world : Bukkit.getWorlds()) {
            for (Bee bee : world.getEntitiesByClass(Bee.class)) {
                beeManager.getBeeTypeFromEntity(bee).ifPresent(beeType -> {
                    if (Math.random() < 0.1) {  // 10% chance
                        Location newLocation = findNearbyFlower(bee.getLocation(), beeType);
                        if (newLocation != null) {
                            bee.teleport(newLocation);
                            getLogger().info("Migrated " + beeType.type() + " to new location");
                        }
                    }
                });
            }
        }
    }

    private Location findNearbyFlower(Location origin, BeeType beeType) {
        // Search for flower blocks in 50 block radius
        for (int x = -50; x <= 50; x++) {
            for (int z = -50; z <= 50; z++) {
                Block block = origin.clone().add(x, 0, z).getBlock();
                if (beeType.isFlower(block)) {
                    return block.getLocation().add(0.5, 1, 0.5);
                }
            }
        }
        return null;
    }
}
```

## Best Practices

1. **Always use Optional**: Handle missing data gracefully
2. **Check dependencies**: Verify MoreBees is loaded before accessing API
3. **Use managers**: Don't bypass the manager system
4. **Persistent data**: Use Keys enum for consistent data access
5. **Thread safety**: Most operations are not thread-safe, use Bukkit scheduler
6. **Event priority**: Use `MONITOR` priority for stat tracking, `NORMAL` for modifications
7. **Performance**: Cache manager references, don't fetch on every call
8. **Null checks**: Always validate entities and items before processing

## Troubleshooting

### ClassNotFoundException
**Problem:** `fr.traqueur.morebees.api.BeePlugin not found`
**Solution:** Add MoreBees as `depend` or `softdepend` in plugin.yml

### NoSuchElementException from getManager
**Problem:** No provider found for the manager
**Solution:** Ensure MoreBees is enabled before accessing API

### NoSuchElementException
**Problem:** `Optional.get()` called on empty Optional
**Solution:** Use `ifPresent()` or `orElse()` instead

## Support

- **API Changes**: Check changelog for breaking changes
- **Backwards Compatibility**: API maintains compatibility within major versions
- **Deprecation**: Deprecated methods include migration instructions
- **Questions**: Join Discord or open GitHub issue

## Next Steps

- **Explore Hooks**: See [HOOKS.md](HOOKS.md) for integration examples
- **Configuration**: Read [CONFIGURATION.md](CONFIGURATION.md) for settings
- **Examples**: Check GitHub repository for more examples