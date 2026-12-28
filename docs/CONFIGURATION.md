# MoreBees Configuration Guide

Complete reference for all MoreBees configuration files with examples and best practices.

## Table of Contents

- [Configuration Files Overview](#configuration-files-overview)
- [config.yml](#configyml)
- [breeds.yml](#breedsyml)
- [upgrades.yml](#upgradesyml)
- [messages.yml](#messagesyml)
- [ItemStackWrapper Format](#itemstackwrapper-format)
- [Recipe files](#recipe-files)
- [Advanced Configuration](#advanced-configuration)

## Configuration Files Overview

MoreBees uses four YAML configuration files:

| File           | Purpose                         | Auto-Generated |
|----------------|---------------------------------|----------------|
| `config.yml`   | Main settings, bee types, tools | Yes            |
| `breeds.yml`   | Breeding rules and mutations    | Yes            |
| `upgrades.yml` | Beehive upgrade definitions     | Yes            |
| `messages.yml` | Translatable messages           | Yes            |

Crafting recipes are in the `recipes/` folder, see [Recipe files](#recipe-files).

All files support:
- **MiniMessage** color/formatting tags
- **Hot reload** via `/morebees reload` command
- **Validation** on load with error messages
- **Comments**, like any YAML file

Missing files are created at startup. The plugin does not add new options to existing files. A new message uses its default text until you add it.

`/morebees reload` applies `config.yml`, `breeds.yml` and `upgrades.yml` together. If one of them is wrong, nothing changes and the message says which file and why. A name in `foods`, `flowers` or `blocks` that no item or block has is reported in the console, with the closest name. A mistake in `messages.yml` only affects the messages that are wrong.

## config.yml

Main configuration file containing global settings, bee types, and tools.

### Structure

```yaml
# Enable debug logging
debug: false

# ModelEngine animation for flying bees
fly-animation: "fly"

# Bee type definitions
bees: [ ... ]

# Bee tools
bee-box: { ... }
bee-box-size: 10
bee-jar: { ... }

# Optional beehive lore
beehive-lore: [ ... ]
```

### Global Settings

#### debug
```yaml
debug: false
```
- **Type**: Boolean (required)
- **Description**: Enable verbose logging for troubleshooting
- **Usage**: Set to `true` to write detailed logs to `logs/latest.log` (they are not shown in the console)

#### fly-animation
```yaml
fly-animation: "fly"
```
- **Type**: String (required)
- **Default file value**: `flying`
- **Description**: ModelEngine animation name for flying bees
- **Requires**: ModelEngine plugin installed
- **Usage**: Must match animation name in your ModelEngine models

### Bee Type Definitions

#### Complete Bee Example

```yaml
bees:
  - type: "redstone-bee"
    model-id: 1001
    display-name: "<red>Redstone Bee"
    foods:
      - REDSTONE
      - REDSTONE_BLOCK
    flowers:
      - REDSTONE_ORE
      - DEEPSLATE_REDSTONE_ORE
      - REDSTONE_BLOCK
    product:
      honey:
        material: HONEYCOMB
        name: "<red>Redstone Honeycomb"
        lore:
          - "<gray>A sweet honeycomb"
          - "<gray>infused with redstone energy"
        model-id: 1001
      honey-block:
        material: HONEYCOMB_BLOCK
        name: "<red>Redstone Honeycomb Block"
        model-id: 1002
      additional:
        material: REDSTONE_ORE
        name: "<red>Redstone Ore"
    model: "redstone_bee"
```

#### Field Reference

##### type
```yaml
type: "redstone-bee"
```
- **Type**: String (required, unique)
- **Description**: Unique identifier for the bee type
- **Naming**: Use lowercase with hyphens (kebab-case)
- **Usage**: Referenced in commands, breeds, mutations
- **Reserved**: `normal` is the built-in vanilla bee, a type declared with this id is ignored
- **Renaming or removing it**: See [Renamed or Removed Types](#renamed-or-removed-types)

##### model-id
```yaml
model-id: 1001
```
- **Type**: Integer (optional)
- **Description**: CustomModelData for spawn egg visual
- **Range**: Positive integers (0 or less is ignored)
- **Usage**: Match with resource pack custom models

##### display-name
```yaml
display-name: "<red>Redstone Bee"
```
- **Type**: String (required)
- **Description**: Human-readable bee name
- **Format**: MiniMessage tags supported
- **Examples**:
  - `"<gradient:red:gold>Fire Bee</gradient>"`
  - `"<rainbow>Rainbow Bee"`
  - `"<bold><blue>Ice Bee"`
- **Names**: Bees of the type get this name, and follow it after a reload. A name given by a player, a command or another plugin is kept

##### foods
```yaml
foods:
  - REDSTONE
  - REDSTONE_BLOCK
```
- **Type**: String list (required)
- **Description**: Items players can feed to this bee
- **Values**: Bukkit Material names or custom item IDs
- **Usage**: Right-click bee with food to breed/grow
- **Notes**:
  - Supports custom items from ItemsAdder, Oraxen, Nexo
  - Format: `namespace:item_id` for ItemsAdder, `item_id` (no prefix) for Oraxen and Nexo
  - A custom bee does not eat the flowers of vanilla bees unless they are listed here

##### flowers
```yaml
flowers:
  - REDSTONE_ORE
  - REDSTONE_BLOCK
```
- **Type**: String list (required)
- **Description**: Blocks this bee pollinates
- **Values**: Bukkit Material names or custom block IDs
- **Usage**: Bee seeks these blocks and collects nectar
- **Notes**:
  - Supports custom blocks from ItemsAdder, Oraxen, Nexo
  - Format: `namespace:block_id` for ItemsAdder, `block_id` (no prefix) for Oraxen and Nexo

##### product
```yaml
product:
  honey: { ... }
  honey-block: { ... }
  additional: { ... }
```
- **Type**: Object (required)
- **Description**: Products generated by this bee type
- **Fields**:
  - `honey`: Single honeycomb item
  - `honey-block`: Honeycomb block item
  - `additional`: Extra product (e.g., ore, gem)
  - All three are required

See [ItemStackWrapper Format](#itemstackwrapper-format) for product field structure.

##### model
```yaml
model: "redstone_bee"
```
- **Type**: String (optional)
- **Description**: ModelEngine model ID
- **Requires**: ModelEngine plugin installed
- **Usage**: Replaces bee entity with 3D model
- **Notes**: Must match model registered in ModelEngine

#### Renamed or Removed Types

Bees, honey, eggs, jars and boxes are saved with the `type` of the bee. If it is no longer in `config.yml`, nothing is lost:

- The bees behave like normal bees and keep their name. Their babies get the type of the other parent, or are normal bees.
- Their honey stays in the hive when it is harvested.
- The console says once which type is missing, and again after each reload.

Put the type back, then run `/morebees reload`: everything works again. A new name is a new type: the old bees do not follow it.

### Tool Configuration

#### Bee Box

```yaml
bee-box:
  material: CHEST
  name: "<gold><bold>Bee Box"
  lore:
    - "<gray>A box for storing bees"
    - "%bees%"
  model-id: 2001

bee-box-size: 10
```

**Fields:**
- `bee-box`: ItemStackWrapper for the tool item
- `bee-box-size`: Maximum bees storable (integer)

**Usage:**
- Right-click bee to capture
- Right-click a block or air to release one
- Sneak + Right-click to release all
- `%bees%` in the lore shows the captured bees

#### Bee Jar

```yaml
bee-jar:
  material: GLASS_BOTTLE
  name: "<aqua><bold>Bee Jar"
  lore:
    - "<gray>A jar for storing one bee"
    - "%bee%"
  model-id: 2002
```

**Fields:**
- `bee-jar`: ItemStackWrapper for the tool item

**Capacity:** Always 1 bee (hardcoded)

### Beehive Lore

```yaml
beehive-lore:
  - "<yellow>Custom Beehive"
  - "<gray>Max bees: %max-bees%"
  - "<gray>Production: %production-multiplier%x"
  - "<gray>Honey blocks: %produce-blocks%"
```

**Type:** String list (optional)
**Description:** Lore of an upgraded beehive when you break it and get it as an item
**Format:** MiniMessage tags supported
**Usage:** Helps players identify upgraded beehives
**Placeholders:** `%max-bees%`, `%production-multiplier%`, `%produce-blocks%`

## breeds.yml

Defines breeding rules and mutation triggers.

### Structure

```yaml
breeds:
  - parents: [...]
    child: "..."
    chance: 0.5

mutations:
  - parent: "..."
    child: "..."
    blocks: [...]
    chance: 0.5         # optional
    conditions: { ... } # optional, also for breeds
```

### Breeding Rules

#### Complete Breed Example

```yaml
breeds:
  - parents:
      - "redstone-bee"
      - "diamond-bee"
    child: "emerald-bee"
    chance: 0.25
mutations: []   # both keys are required in breeds.yml
```

#### Field Reference

##### parents
```yaml
parents:
  - "redstone-bee"
  - "diamond-bee"
```
- **Type**: String list (required, exactly 2)
- **Description**: Bee types that can breed together
- **Order**: Doesn't matter (order is normalized)
- **Validation**: Both types should exist in `config.yml` (a warning is logged if not)

##### child
```yaml
child: "emerald-bee"
```
- **Type**: String (required)
- **Description**: Resulting bee type
- **Validation**: Should exist in `config.yml` (a warning is logged if not)

##### chance
```yaml
chance: 0.25
```
- **Type**: Double (required)
- **Range**: 0.0 to 1.0
- **Description**: Probability of special breed
- **Examples**:
  - `0.0` = Never (always inherit parent)
  - `0.25` = 25% chance
  - `0.5` = 50% chance
  - `1.0` = Always

**Fallback Behavior:** If chance fails, baby randomly inherits one parent's type.

##### conditions

Optional. Where and when the breed exists, see [Conditions](#place-and-time-conditions). When they are not met, the next breed with the same parents is tried, then the baby inherits one parent's type.

#### Breeding Examples

**Common Offspring (75% chance):**
```yaml
- parents: ["bee-a", "bee-b"]
  child: "bee-c"
  chance: 0.75
```

**Rare Offspring (10% chance):**
```yaml
- parents: ["common-bee", "common-bee"]
  child: "rare-bee"
  chance: 0.1
```

**Same-Type Breeding:**
```yaml
- parents: ["gold-bee", "gold-bee"]
  child: "gold-bee"
  chance: 1.0
```

### Mutation Rules

#### Complete Mutation Example

```yaml
breeds: []   # both keys are required in breeds.yml
mutations:
  - parent: "redstone-bee"
    child: "diamond-bee"
    blocks:
      - DIAMOND_ORE
      - DEEPSLATE_DIAMOND_ORE
      - DIAMOND_BLOCK
```

#### Field Reference

##### parent
```yaml
parent: "redstone-bee"
```
- **Type**: String (required)
- **Description**: Starting bee type
- **Validation**: Should exist in `config.yml` (a warning is logged if not)

##### child
```yaml
child: "diamond-bee"
```
- **Type**: String (required)
- **Description**: Mutated bee type
- **Validation**: Should exist in `config.yml` (a warning is logged if not)

##### blocks
```yaml
blocks:
  - DIAMOND_ORE
  - DEEPSLATE_DIAMOND_ORE
```
- **Type**: String list (required)
- **Description**: Blocks that trigger mutation
- **Values**: Bukkit Material names or custom block IDs
- **Usage**: Bee with nectar flies over these blocks
- **Effect**: The block under the bee is destroyed, the bee drops the child egg. Both halves of a door, a bed or a tall flower are destroyed
- **Protection**: Nothing happens if a protection plugin refuses the change, or if the block contains items (a chest for example). The bee tries again after 5 seconds. With WorldGuard, use the [`bee-mutation` flag](HOOKS.md#worldguard-integration)
- **Notes**: Supports custom blocks (ItemsAdder, Oraxen, Nexo), see [Custom Blocks](HOOKS.md#custom-blocks-as-flowers-and-mutation-blocks)

##### chance
```yaml
chance: 0.25
```
- **Type**: Double (optional, default `1.0`)
- **Range**: 0.0 to 1.0
- **Description**: Chance of each try. When it fails, the bee loses its nectar and the block stays. The bee has to find a flower before it tries again

##### conditions

Optional. Where and when the mutation exists, see [Conditions](#place-and-time-conditions). When they are not met, nothing happens and the bee keeps its nectar.

#### Mutation Examples

**Ore-Based Mutation:**
```yaml
- parent: "stone-bee"
  child: "iron-bee"
  blocks:
    - IRON_ORE
    - DEEPSLATE_IRON_ORE
```

**Multiple Mutation Paths:**
```yaml
- parent: "base-bee"
  child: "fire-bee"
  blocks:
    - LAVA
    - MAGMA_BLOCK

- parent: "base-bee"
  child: "ice-bee"
  blocks:
    - ICE
    - PACKED_ICE
```

### Place and Time Conditions

Breeds and mutations can depend on the place and on the time. Every condition is optional, and all the ones you write have to be met.

```yaml
mutations:
  - parent: "redstone-bee"
    child: "emerald-bee"
    blocks: [REDSTONE_ORE]
    chance: 0.25
    conditions:
      biomes:
        - lush_caves
        - "my_datapack:crystal_caves"
      weather: rain
      time: day
```

| Key       | Values                     | Meaning |
|-----------|----------------------------|---------|
| `biomes`  | Biome ids                  | One of these biomes. `minecraft:` can be left out. A biome that does not exist is reported in the console |
| `weather` | `clear`, `rain`, `thunder` | The weather of the world, even in a biome where it never rains. `rain` includes thunderstorms |
| `time`    | `day`, `night`             | `day` is from 0 to 12999, `night` from 13000 to 23999 |

Bees that have a hive go back to it at night and when it rains. For a mutation in these conditions, use bees without a hive.

## upgrades.yml

Defines beehive upgrade items and their effects. Players apply and remove an upgrade on the **front face** of the hive (the side with the entrance).

### Structure

```yaml
upgrades:
  - id: "..."
    max-bees: 5
    production-multiplier: 1.5
    produce-blocks: true
    item: { ... }
```

### Complete Upgrade Example

```yaml
upgrades:
  - id: "level-1"
    max-bees: 5
    production-multiplier: 1.5
    produce-blocks: false
    item:
      material: COPPER_INGOT
      name: "<gold>Beehive Upgrade - Level 1"
      lore:
        - "<gray>Max Bees: <yellow>5"
        - "<gray>Production: <yellow>1.5x"
        - " "
        - "<gray>Right-click the front of a beehive"
      model-id: 3001

  - id: "level-2"
    max-bees: 7
    production-multiplier: 2.0
    produce-blocks: true
    item:
      material: GOLD_INGOT
      name: "<gold>Beehive Upgrade - Level 2"
      lore:
        - "<gray>Max Bees: <yellow>7"
        - "<gray>Production: <yellow>2.0x"
        - "<gray>Produces: <yellow>Honey Blocks"
        - " "
        - "<gray>Right-click the front of a beehive"
      model-id: 3002
```

### Field Reference

#### id
```yaml
id: "level-1"
```
- **Type**: String (required, unique)
- **Description**: Unique identifier for upgrade
- **Naming**: Use lowercase with hyphens
- **Usage**: Referenced in commands
- **Renaming or removing it**: The hives keep the upgrade and its icon, but it has no effect and cannot be removed or replaced. The console says which one is missing. Put it back and run `/morebees reload` to use it again. If such a hive is destroyed by an explosion or fire, its upgrade is lost

#### max-bees
```yaml
max-bees: 5
```
- **Type**: Integer (required)
- **Vanilla value**: 3
- **Range**: 1 to 10 (recommended)
- **Description**: Maximum bees that can occupy hive
- **Effect**: More bees can live in the hive

#### production-multiplier
```yaml
production-multiplier: 1.5
```
- **Type**: Double (required)
- **Without upgrade**: 1.0
- **Range**: 0.1 to 10.0 (recommended)
- **Description**: Multiplies the honey dropped when the hive is harvested with shears, by a player or a dispenser. It does not change the speed
- **Examples**:
  - `1.0` = Same amount
  - `1.5` = 50% more (rounded down)
  - `2.0` = Twice as much

#### produce-blocks
```yaml
produce-blocks: true
```
- **Type**: Boolean (required)
- **Description**: Choose what the harvest drops
- **Effect**:
  - `true`: Drops honey blocks instead of honeycombs
  - `false`: Drops honeycombs

#### item
```yaml
item:
  material: COPPER_INGOT
  name: "<gold>Upgrade Name"
  lore: [...]
  model-id: 3001
```
- **Type**: ItemStackWrapper (required)
- **Description**: The upgrade item players receive
- See [ItemStackWrapper Format](#itemstackwrapper-format)

### Upgrade Progression Example

```yaml
upgrades:
  # Starter upgrade
  - id: "basic"
    max-bees: 4
    production-multiplier: 1.2
    produce-blocks: false
    item: { material: COPPER_INGOT, name: "<gold>Basic Upgrade" }

  # Mid-tier upgrade
  - id: "advanced"
    max-bees: 6
    production-multiplier: 1.75
    produce-blocks: true
    item: { material: GOLD_INGOT, name: "<gold>Advanced Upgrade" }

  # End-game upgrade
  - id: "supreme"
    max-bees: 10
    production-multiplier: 3.0
    produce-blocks: true
    item: { material: NETHERITE_INGOT, name: "<gold>Supreme Upgrade" }
```

## messages.yml

Translatable messages for commands and feedback.

### Structure

The file is a flat list: one key per message. If a key is missing, for example after an update, its default text is used and the console says which one. The other messages are kept.

This is the default file:

```yaml
command-help-title: "<green>%plugin% %version% <gray>by <gold>%authors%<gray> - Commands List"
command-syntax: "<white>%usage% <gray>► <gold>%description%"

reload-command-desc: "<gray>Reloads the plugin configuration."
reload-success: "<green>Configuration reloaded successfully!"

command-amount-invalid: "<red>Invalid amount for %amount%! Please choose a number between 1 and %max-amount%."

egg-command-desc: "<gray>Gives you a bee egg."
egg-command-success: "<green>Successfully given %amount% %beetype% egg(s) to %player%!"

spawn-command-desc: "<gray>Spawn a bee at the player location."
spawn-command-success: "<green>Successfully spawned a %beetype% bee at your location!"

honey-command-desc: "<gray>Gives you honey from a bee type."
honey-command-success: "<green>Successfully given %amount% honey from %beetype% to %player%!"

empty-bee-jar: "<red>Empty"
empty-bee-box: "<red>Empty"
bee-jar-content: "%beetype%"
bee-box-content: "%beetype% x%amount%"

tool-full: "<red>Your %tool% is already full!"

tool-command-desc: "<gray>Gives a tool to a player."
tool-command-success: "<green>Successfully given %tool% to %player%!"

produce-blocks-no: "<red>No"
produce-blocks-yes: "<green>Yes"

upgrade-command-desc: "<gray>Gives an upgrade to a player."
upgrade-command-success: "<green>Successfully given %upgrade% to %player%!"
```

### Message Format

All messages support:
- **MiniMessage** tags for colors/formatting
- **Placeholders** for dynamic values
- **Multi-line** text with `\n`

### Placeholders

Each placeholder only works in the messages listed.

| Placeholder    | Messages                                                                    |
|----------------|-----------------------------------------------------------------------------|
| `%plugin%`     | `command-help-title`                                                        |
| `%version%`    | `command-help-title`                                                        |
| `%authors%`    | `command-help-title`                                                        |
| `%usage%`      | `command-syntax`                                                            |
| `%description%`| `command-syntax`                                                            |
| `%amount%`     | `command-amount-invalid`, `egg-command-success`, `honey-command-success`, `bee-box-content` |
| `%max-amount%` | `command-amount-invalid`                                                    |
| `%beetype%`    | egg, spawn and honey success messages, `bee-jar-content`, `bee-box-content` |
| `%player%`     | egg, honey, tool and upgrade success messages                               |
| `%tool%`       | `tool-full`, `tool-command-success`                                         |
| `%upgrade%`    | `upgrade-command-success`                                                   |

## ItemStackWrapper Format

Reusable format for defining items in configuration.

### Complete Format

```yaml
material: MATERIAL_NAME
name: "<color>Display Name"
lore:
  - "<gray>Lore line 1"
  - "<gray>Lore line 2"
model-id: 12345
```

### Field Reference

#### material
```yaml
material: HONEYCOMB
```
- **Type**: String (required)
- **Values**:
  - Bukkit Material name (e.g., `DIAMOND`, `STONE`)
  - Custom item ID (e.g., `namespace:ruby` for ItemsAdder, `emerald_sword` for Oraxen or Nexo)
- **Validation**: Material/item must exist

#### name
```yaml
name: "<red>Redstone Honeycomb"
```
- **Type**: String (optional)
- **Description**: Item display name
- **Format**: MiniMessage tags supported
- **Default**: Material's default name if omitted

#### lore
```yaml
lore:
  - "<gray>First line"
  - "<gray>Second line"
  - " "
  - "<yellow>Third line after blank"
```
- **Type**: String list (optional)
- **Description**: Item lore (tooltip text)
- **Format**: MiniMessage tags supported
- **Notes**: Empty strings are removed. Use `" "` for a blank line

#### model-id
```yaml
model-id: 1001
```
- **Type**: Integer (optional)
- **Description**: CustomModelData NBT value
- **Usage**: Link to resource pack models
- **Range**: Positive integers (0 or less is ignored)

### Examples

**Simple Item (vanilla):**
```yaml
material: DIAMOND
```

**Renamed Item:**
```yaml
material: STICK
name: "<gold>Magic Wand"
```

**Custom Model Item:**
```yaml
material: IRON_INGOT
name: "<aqua>Custom Coin"
model-id: 5001
```

**Custom Plugin Item:**
```yaml
material: namespace:ruby
name: "<red>Ruby Gem"
lore:
  - "<gray>A precious red gem"
```

**Complete Item:**
```yaml
material: HONEYCOMB
name: "<gradient:gold:yellow>Golden Honeycomb"
lore:
  - "<gray>A rare honeycomb variant"
  - "<gray>produced by special bees"
  - " "
  - "<gold>Crafting Ingredient"
model-id: 2001
```

## Recipe files

Each file of the `recipes/` folder is one recipe. MoreBees creates the folder with the recipes of the tools and of the upgrades. You can change them, or add your own files:

```yaml
type: shaped
pattern:
  - "###"
  - "#H#"
  - "###"
ingredients:
  "#": "#planks"
  H: honeycomb
result:
  item: "morebees:BEE_BOX"
  amount: 1
```

| Item                          | How to write it                     |
|-------------------------------|-------------------------------------|
| A vanilla item                | `honeycomb`                         |
| A tag (ingredients only)      | `"#planks"`                         |
| A tool                        | `morebees:BEE_BOX`, `morebees:BEE_JAR` |
| An upgrade                    | `morebees:` and its id: `morebees:level-1` |
| An item of another plugin     | `itemsadder:namespace:item_id`, `nexo:item_id`, `oraxen:item_id` |

A wrong file is skipped, and the console says which field to fix. The other recipes still work. `/morebees reload` reads the files again.

The [RecipesAPI documentation](https://github.com/Traqueur-Dev/RecipesAPI/blob/main/docs/files.md) lists the other types of recipes and all the fields.

### Files from MoreBees 1.3 or older

The format of the recipe files changed. The old files are not read any more, and the console names each of them.

- If you never changed them, delete the `recipes/` folder and restart the server: MoreBees creates it again.
- If you changed them, rewrite them with the new format. The [migration guide of RecipesAPI](https://github.com/Traqueur-Dev/RecipesAPI/blob/main/MIGRATING.md#recipe-files) shows each change.

## Advanced Configuration

### MiniMessage Tags

Commonly used formatting tags:

**Colors:**
```
<red>, <green>, <blue>, <yellow>, <aqua>, <gold>
<dark_red>, <dark_green>, <dark_blue>, <gray>, <dark_gray>
<white>, <black>
```

**Gradients:**
```
<gradient:red:blue>Text</gradient>
<gradient:#FF0000:#0000FF>Hex colors</gradient>
```

**Rainbow:**
```
<rainbow>Rainbow text</rainbow>
<rainbow:!>Inverted rainbow</rainbow:!>
```

**Formatting:**
```
<bold>Bold</bold>
<italic>Italic</italic>
<underlined>Underlined</underlined>
<strikethrough>Strikethrough</strikethrough>
<obfuscated>Random</obfuscated>
```

**Reset:**
```
<reset>Removes all formatting</reset>
```

### Custom Item Integration

#### ItemsAdder
```yaml
material: "namespace:item_id"
```

#### Oraxen
```yaml
material: "item_id"
```

#### Nexo
```yaml
material: "item_id"
```

**Note:** Custom items require the respective plugin installed.

**In recipe files** (`recipes/` folder), custom items need a prefix: `itemsadder:namespace:item_id`, `nexo:item_id` or `oraxen:item_id`. It works for the ingredients and for the result.

### Configuration Tips

1. **Use Comments**: Document complex settings
2. **Test Incrementally**: Add one bee type at a time
3. **Validate YAML**: Use online validators to check syntax
4. **Backup Configs**: Before major changes
5. **Reload Often**: Use `/morebees reload` to test changes
6. **Check Console**: Validation errors appear on reload

### Common Mistakes

❌ **Invalid YAML indentation:**
```text
bees:
  - type: "bee"
   display-name: "Bee"  # Wrong: not aligned with "type"
```

✅ **Correct indentation:**
```text
bees:
  - type: "bee"
    display-name: "Bee"
```

❌ **Missing required fields:**
```yaml
- type: "bee"
  # Missing display-name, foods, flowers, product
```

✅ **All required fields:**
```yaml
bees:
  - type: "bee"
    display-name: "Bee"
    foods: [SUGAR]
    flowers: [POPPY]
    product:
      honey:
        material: HONEYCOMB
      honey-block:
        material: HONEYCOMB_BLOCK
      additional:
        material: SUGAR
```

❌ **Invalid bee type reference:**
```yaml
breeds:
  - parents: ["nonexistent-bee", "other-bee"]  # Warning in console
    child: "other-bee"
    chance: 0.5
mutations: []
```

✅ **Valid references:**
```yaml
breeds:
  - parents: ["redstone-bee", "diamond-bee"]
    child: "emerald-bee"
    chance: 0.5
mutations: []
```

## Next Steps

- **Test Configuration**: Use `/morebees reload` and check console
- **Explore Examples**: See community configs on Discord
- **API Integration**: Read [API.md](API.md) for plugin development
- **Hooks Setup**: Check [HOOKS.md](HOOKS.md) for custom items