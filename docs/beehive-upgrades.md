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

If you remove `level-1`, `level-2` or `level-3`, also delete its file in the `recipes/` folder. To let players craft yours, [add a recipe](recipes.md).
