# Use Nexo, Oraxen, ItemsAdder or CraftEngine items

Write the id of the item where you would write the name of a Minecraft item. MoreBees finds the plugin on its own.

| Plugin | In the config files | In a recipe or a machine file |
|--------|---------------------|------------------|
| Nexo | `mythril` | `nexo:mythril` |
| Oraxen | `mythril` | `oraxen:mythril` |
| ItemsAdder | `my_pack:mythril` | `itemsadder:my_pack:mythril` |
| CraftEngine | `my_pack:mythril` | `craftengine:my_pack:mythril` |

Only the files of `recipes/` and `machines/` need the name of the plugin.

## A complete bee

With Nexo or Oraxen, and the items `mythril`, `mythril_ore` and `mythril_comb`. Your `config.yml` already has the line `bees:`, so add only what is under it:

```yaml
bees:
  - type: mythril-bee
    display-name: "<aqua>Mythril Bee"
    foods: [mythril]
    flowers: [mythril_ore]
    product:
      honey:
        material: mythril_comb
      honey-block:
        material: HONEYCOMB_BLOCK
        name: "<aqua>Mythril Honeycomb Block"
      additional:
        material: mythril
```

With ItemsAdder or CraftEngine, only the ids change: `my_pack:mythril`, `my_pack:mythril_ore` and `my_pack:mythril_comb`.

You can mix Minecraft items and custom items. If two plugins have an item with the same id, MoreBees takes one of them: use different ids. If you leave out `name` and `lore`, the item keeps the ones of its plugin.

## Blocks for flowers and mutations

Write the id of the item that places the block. Bees only see blocks. A piece of furniture without any block in the world cannot be a flower.

| Plugin | Works | Does not work |
|--------|-------|---------------|
| Nexo | Note, string and chorus blocks | Furniture |
| Oraxen | Note, string, chorus and shaped blocks, furniture with a barrier | Mushroom blocks, which only old versions of Oraxen have |
| ItemsAdder | Blocks, solid furniture | Furniture that you can walk through |
| CraftEngine | Blocks | Furniture |

A mutation removes the block and does not drop its item. Oraxen furniture that stores items stays in place.

## Check the ids

Each plugin loads its items a moment after the start. Then MoreBees reads all the names of `foods`, `flowers` and `blocks`, and the console warns you about the wrong ones.
