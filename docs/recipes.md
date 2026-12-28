# Recipes

## Honey

Each bee gets its three recipes on its own, from its `product`. You have nothing to write:

- 1 honeycomb gives 1 `additional`
- 4 honeycombs in a square give 1 honey block
- 1 honey block gives 4 honeycombs

## Tools and upgrades

The recipes of the jar, the box and the upgrades are in `plugins/MoreBees/recipes/`, one file each. Change them or add your own. For example, this makes the bee jar cheaper:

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
| Of Nexo | `"nexo:my_item"` |
| Of Oraxen | `"oraxen:my_item"` |
| Of ItemsAdder | `"itemsadder:my_pack:my_item"` |

The [RecipesAPI documentation](https://github.com/Traqueur-Dev/RecipesAPI/blob/main/docs/files.md) has the other types of recipes, such as furnaces and stonecutters, and the optional keys, such as `group` and `category`, which sort the recipe book.

## Files from MoreBees 1.3 or older

They are not read any more, and the console names them.

- If you never changed them, delete the `recipes/` folder and restart the server. MoreBees creates it again.
- If you did, the [migration guide](https://github.com/Traqueur-Dev/RecipesAPI/blob/main/MIGRATING.md#recipe-files) shows what to change.
