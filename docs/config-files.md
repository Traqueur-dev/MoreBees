# Configuration files

Everything is in `plugins/MoreBees/`:

| File | What is inside |
|------|----------------|
| [config.yml](#configyml) | The bees, the jar and the box |
| [breeds.yml](#breedsyml) | Breeding and mutations |
| [upgrades.yml](#upgradesyml) | Beehive upgrades |
| [centrifuge.yml](centrifuges.md#change-what-the-honeycombs-give) | What the honeycombs give in a centrifuge |
| [machines/](centrifuges.md#change-a-machine-or-add-one) | The centrifuges, one file each |
| [messages.yml](messages.md) | The texts of the plugin |
| [recipes/](recipes.md) | The recipes of the tools, upgrades and centrifuges |

`/morebees reload` reads all of them again. If `config.yml`, `breeds.yml`, `upgrades.yml` or `centrifuge.yml` has a mistake, nothing changes and the message gives the file and the line. At startup, the same mistake stops the plugin.

An update never changes your files. New options are in the [changelog](https://github.com/Traqueur-dev/MoreBees/blob/main/CHANGELOG.md).

Names and lore use [MiniMessage](https://docs.papermc.io/adventure/minimessage/format/) for the colors: `<red>`, `<#FFAA00>`, `<bold>`.

## config.yml

| Key | Required | What it does |
|-----|----------|--------------|
| `debug` | yes | `true` writes more details in `logs/latest.log`, not in the console |
| `fly-animation` | yes | The animation of the [3D models](3d-models.md). Without a plugin for the models, leave it as it is |
| `honey-crafting` | no | `false` removes the [recipes of the honey](recipes.md#honey). Without it, `true` |
| `bees` | yes | The list of [bees](#bees) |
| `bee-jar` | yes | The [item](#items) of the bee jar. `%bee%` in the lore is the bee inside |
| `bee-box` | yes | The [item](#items) of the bee box. `%bees%` in the lore is the list of bees inside |
| `bee-box-size` | yes | How many bees the box takes |
| `beehive-lore` | no | The lore of a broken hive that has an upgrade. It can use `%max-bees%`, `%production-multiplier%` and `%produce-blocks%` |

### Bees

[Create a bee](create-a-bee.md) shows a complete one.

| Key | Required | What it does |
|-----|----------|--------------|
| `type` | yes | The id: letters, digits and `_ - . +`. `normal` is taken by the bee of Minecraft |
| `display-name` | yes | The name above the bee. A name given with a name tag replaces it |
| `foods` | yes | Items that make it breed and grow |
| `flowers` | yes | Blocks where it takes nectar |
| `product.honey` | yes | The [item](#items) of the honeycomb |
| `product.honey-block` | yes | The [item](#items) of the honey block |
| `product.additional` | yes | The [item](#items) that a honeycomb gives in a [centrifuge](centrifuges.md). For several items, [add by-products](centrifuges.md#change-what-the-honeycombs-give) |
| `model-id` | no | The custom model data of the spawn egg, for a resource pack |
| `model` | no | The id of its [3D model](3d-models.md) |
| `color` | no | Its color in a [jar or a box](catch-bees.md#give-them-their-own-look), with a resource pack: `"#FFAA00"`, with the quotes, or `gold`. Without it, the first color of `display-name` |

### Rename or remove a bee

Bees, eggs, honey and tools remember the `type`. If you remove it from the file, nothing is lost: its bees act like normal bees, its honey waits in the hives, and the console tells you which type is missing. Put it back and everything works again.

A new `type` is a new bee. The old bees do not follow it.

## breeds.yml

[Breeding and mutations](breeding-and-mutations.md) shows how to use it. Both lists are required, and can be empty: `[]`.

### breeds

| Key | Required | What it does |
|-----|----------|--------------|
| `parents` | yes | Two types, in any order. They can be the same |
| `child` | yes | The type of the baby |
| `chance` | yes | From `0.0`, never, to `1.0`, always |
| `conditions` | no | [Biomes, weather and time](breeding-and-mutations.md#chance-and-conditions) |

If several breeds have the same parents, the first one whose conditions are met is used.

### mutations

| Key | Required | What it does |
|-----|----------|--------------|
| `parent` | yes | The type of the bee that flies over the block |
| `child` | yes | The type of the egg it drops |
| `blocks` | yes | The blocks that make it mutate |
| `chance` | no | From `0.0` to `1.0`. Without it, the mutation always works |
| `conditions` | no | [Biomes, weather and time](breeding-and-mutations.md#chance-and-conditions) |

## upgrades.yml

[Beehive upgrades](beehive-upgrades.md) shows how to use it.

| Key | Required | What it does |
|-----|----------|--------------|
| `id` | yes | Letters, digits and `_ - . +` |
| `max-bees` | yes | How many bees the hive takes |
| `production-multiplier` | yes | Multiplies the harvest with shears, rounded down |
| `produce-blocks` | yes | `true` gives honey blocks instead of honeycombs |
| `item` | yes | The [item](#items) of the upgrade. Its lore can use `%max-bees%`, `%production-multiplier%` and `%produce-blocks%` |
| `display.scale` | no | The size of the item on the hive. `1.0` is as large as the hive. Without it, `0.3` |
| `display.offset-x` | no | How far to the right of the centre of the front, in blocks. Negative goes left. Without it, `0.15` |
| `display.offset-y` | no | How far above the centre of the front, in blocks. Negative goes down. Without it, `0.15` |

If you remove an upgrade that hives still have, it has no effect and players cannot take it off until you put it back. If the hive is destroyed, it drops a paper with the id of the upgrade. This paper works as the upgrade once you put it back.

## Items

Honey, tools and upgrades are all written like this:

```yaml
material: HONEYCOMB
name: "<gold>Golden Honeycomb"
lore:
  - "<gray>Made by golden bees"
model-id: 1001
```

| Key | Required | What it does |
|-----|----------|--------------|
| `material` | yes | A [Minecraft item](https://jd.papermc.io/paper/1.21.4/org/bukkit/Material.html) in capitals, or a [custom item](custom-items.md) |
| `name` | no | The name of the item |
| `lore` | no | The lines under the name. Write `" "` for an empty line |
| `model-id` | no | The custom model data, for a resource pack |
