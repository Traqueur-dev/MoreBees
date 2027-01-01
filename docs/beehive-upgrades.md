# Beehive upgrades

An upgrade changes how many bees a hive takes and what it gives. The plugin comes with three:

| Upgrade | Bees | Harvest |
|---------|------|---------|
| `level-1` | 3 | 1.5 times the honeycombs |
| `level-2` | 6 | 2 times the honeycombs |
| `level-3` | 6 | A honey block for each honeycomb, so 4 times the honey |

## Get one

Craft level 1 with a beehive in the middle of 8 short grass, level 2 with a level 1 in the middle of 8 iron ingots, and level 3 with a level 2 in the middle of 8 gold ingots. Or use the command:

```
/morebees upgrade <player> level-1
```

## Put it on a hive

Hold the upgrade and right-click the **front** of the hive, the side with the hole. A small icon appears there. If the hive had another upgrade, you get it back.

To take it off, sneak and right-click the front.

A hive that you break keeps its upgrade. A bee nest broken without Silk Touch drops the upgrade.

## Write your own

Upgrades are in `plugins/MoreBees/upgrades.yml`. This is a complete file with one upgrade:

```yaml
upgrades:
  - id: big-hive
    max-bees: 8
    production-multiplier: 3.0
    produce-blocks: false
    item:
      material: NETHERITE_INGOT
      name: "<gold>Big Hive"
      lore:
        - "<gray>Bees: %max-bees%"
        - "<gray>Honey: x%production-multiplier%"
```

| Line | What it does |
|------|--------------|
| `id` | The name used in commands and recipes. Do not change it later: hives with this upgrade would lose its effects |
| `max-bees` | How many bees can live in the hive. A normal hive takes 3 |
| `production-multiplier` | How many honeycombs you get with shears. The hive does not fill faster. The result is rounded down |
| `produce-blocks` | `true` gives a honey block in place of each honeycomb. A block crafts back into 4 honeycombs, so this is 4 times the honey |
| `item` | The item of the upgrade, see [items](config-files.md#items) |
| `display` | Optional: the size and the place of the item on the hive, see [below](#change-how-it-looks-on-the-hive) |

If you remove `level-1`, `level-2` or `level-3`, also delete its file in the `recipes/` folder. To let players craft yours, [add a recipe](recipes.md).

## Change how it looks on the hive

With a resource pack, an upgrade can cover the front of the hive instead of showing a small icon. The [example pack](../examples/upgrade-resource-pack) has a copper, an iron and a gold frame for the three upgrades of the plugin. The players need Minecraft 1.21.4 or newer.

With Nexo, Oraxen, ItemsAdder or CraftEngine, take the [pack made for your plugin](centrifuges.md#give-them-their-own-look) instead: it has the same frames, with nothing to change by hand. Without them:

1. Download `MoreBees-Upgrades-pack-<version>.zip` from the [release](https://github.com/Traqueur-dev/MoreBees/releases) of your version, and give this resource pack to the players.
2. In `upgrades.yml`, add `model-id` to the item and `display` to the upgrade:

   ```yaml
   - id: level-1
     item:
       material: COPPER_INGOT
       model-id: 1001
       # keep the name and the lore
     display:
       scale: 1.0
       offset-x: 0.0
       offset-y: 0.0
     # keep the other lines
   ```

   Use `1002` for `level-2` and `1003` for `level-3`.
3. Run `/morebees reload`. The hives already placed change too.

Without the pack, players see a large ingot on the hive: keep the default `display` if the pack is not required on your server.

It is one item with two models. The files in `assets/minecraft/items/` choose the model from `display_context`: `none` is the item on the hive, and everything else is the icon. In your own model, the south side is the front, and the front of the hive is at `z = 7.7` with a scale of `1.0`.
