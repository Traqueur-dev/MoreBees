# Recipes

## Honey

Each bee gets its recipes on its own, from its `product`. You have nothing to write:

- 4 honeycombs in a square give 1 honey block
- 1 honey block gives 4 honeycombs

With Nexo items, [allow them in the recipes](custom-items.md#let-nexo-items-be-crafted) first.

The `additional` item comes from a [centrifuge](centrifuges.md). To also craft it from 1 honeycomb, set `comb-crafting: true` in `centrifuge.yml`.

## The recipe book

Players unlock a recipe as in Minecraft: as soon as they have one of its ingredients. After `/morebees reload`, online players who already have an ingredient of a new recipe unlock it at once.

## Turn the recipes off

To write all the recipes with another plugin:

1. In `config.yml`, set `honey-crafting: false`. Honeycombs and honey blocks are not crafted into each other any more, and 4 honeycombs of a bee do not give the block of Minecraft either.
2. In `plugins/MoreBees/recipes/`, delete the files of the tools, upgrades and centrifuges you do not want. Keep the folder, even empty: without it, MoreBees creates all the files again.
3. Run `/morebees reload`.

In the other plugin, use the exact items of `/morebees honey` as ingredients and as results: they keep the type of their bee.

## Tools, upgrades and centrifuges

The recipes of the jar, the box, the upgrades and the centrifuges are in `plugins/MoreBees/recipes/`, one file each. Change them or add your own. For example, this makes the bee jar cheaper:

```yaml
type: shapeless
ingredients:
  - glass_bottle
  - honeycomb
result:
  item: "morebees:BEE_JAR"
```

And this is a recipe with a shape:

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

Run `/morebees reload` to read the files again. A file with a mistake is skipped, and the console says what to fix.

## How to write an item

| Item | Write |
|------|-------|
| Of Minecraft | `honeycomb` |
| Any item of a tag, as an ingredient | `"#planks"` |
| A tool | `"morebees:BEE_JAR"` or `"morebees:BEE_BOX"` |
| An upgrade | `"morebees:level-1"`, with its id |
| A centrifuge | `"morebees:centrifuge"`, with the name of its file |
| Of Nexo | `"nexo:my_item"` |
| Of Oraxen | `"oraxen:my_item"` |
| Of ItemsAdder | `"itemsadder:my_pack:my_item"` |
| Of CraftEngine | `"craftengine:my_pack:my_item"` |

The [RecipesAPI documentation](https://github.com/Traqueur-Dev/RecipesAPI/blob/main/docs/files.md) has the other types of recipes, such as furnaces and stonecutters, and the optional keys, such as `group` and `category`, which sort the recipe book.

## Files from MoreBees 1.3 or older

They are not read any more, and the console names them.

- If you never changed them, delete the `recipes/` folder and restart the server. MoreBees creates it again.
- If you did, the [migration guide](https://github.com/Traqueur-Dev/RecipesAPI/blob/main/MIGRATING.md#recipe-files) shows what to change.
