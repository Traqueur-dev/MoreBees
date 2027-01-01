# Breeding and mutations

There are two ways to get a new bee without a command: breed two bees, or let a bee fly over a block. Both are in `plugins/MoreBees/breeds.yml`.

This is a complete file:

```yaml
breeds:
  - parents: [redstone-bee, diamond-bee]
    child: emerald-bee
    chance: 0.25

mutations:
  - parent: normal
    child: redstone-bee
    blocks: [REDSTONE_ORE, DEEPSLATE_REDSTONE_ORE]
```

Run `/morebees reload` after a change. If you have no breed or no mutation, keep the key with an empty list: `breeds: []`.

`normal` is the bee of Minecraft. This mutation comes with the plugin: a wild bee with nectar gives a redstone bee when it flies over redstone ore. If your `breeds.yml` is older than MoreBees 1.4.0, add it yourself, or players need a command to get their first bee.

## Breeding

Feed two adult bees with the `foods` of their type. They have a baby, and wait 5 minutes before the next one.

Here the baby of a redstone bee and a diamond bee is an emerald bee one time out of four. Else it takes the type of one of its parents, at random. It is the same when no breed matches the parents.

The order of the parents does not matter. You can put the same bee twice.

## Mutations

A bee mutates when it carries nectar and flies **just above** one of the `blocks`, with at most one block of air between them. Then:

- the block is destroyed,
- the bee drops an egg of the new type, and loses its nectar.

The bee itself does not change. It does not look for these blocks: guide it with its food, or put them between its flower and its hive.

To guide a bee:

1. Wait until it carries nectar: its back is covered with white dots. Keep the food out of your hands until then, or the bee leaves its flower to follow you.
2. Hold one of the `foods` of its type. For a `normal` bee, hold a flower.
3. Walk over the block and a few steps further. The bee stops before it reaches you, so do not wait on the block.

A chest or another block with items inside is never destroyed.

## Chance and conditions

A mutation can also have a `chance`. When it fails, the bee loses its nectar but the block stays.

Breeds and mutations can have `conditions`:

```yaml
breeds: []
mutations:
  - parent: redstone-bee
    child: emerald-bee
    blocks: [REDSTONE_ORE]
    chance: 0.25
    conditions:
      biomes: [lush_caves, dripstone_caves]
      weather: clear
      time: day
```

| Condition | Values |
|-----------|--------|
| `biomes` | Ids of [biomes](https://jd.papermc.io/paper/1.21.4/org/bukkit/block/Biome.html), in lowercase. For a datapack, write its name first: `my_pack:crystal_caves` |
| `weather` | `clear`, `rain` or `thunder`. `rain` includes thunderstorms |
| `time` | `day` or `night` |

You can use one, two or all of them. All the ones you write have to be met. If they are not, a mutation does not happen and the bee keeps its nectar.

Bees with a hive go home at night and when it rains. For a mutation in these conditions, use bees without a hive.

## Forbid mutations in a region

With [WorldGuard](https://modrinth.com/plugin/worldguard) 7, use the flag `bee-mutation`:

```
/rg flag spawn bee-mutation deny
```

Without this flag, mutations also happen in protected regions.
