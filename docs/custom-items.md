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

## The honeycombs of the example packs

The [example packs](centrifuges.md#give-them-their-own-look) have a honeycomb and a honey block for each of the five bees of the plugin:

![The honeycomb and the honey block of the redstone, emerald, diamond, gold and iron bees](../examples/item-plugins/honeycombs.png)

Install the pack, then change `honey` and `honey-block` of each bee in `config.yml`. Remove their `name` and their `lore`: the pack has the name, and a block loses its lore when it is placed.

```yaml
    product:
      additional:
        material: REDSTONE_ORE
      honey:
        material: morebees:redstone_honeycomb # with Nexo or Oraxen: redstone_honeycomb
      honey-block:
        material: morebees:redstone_honey_block # with Nexo or Oraxen: redstone_honey_block
```

For the other bees, write `emerald`, `diamond`, `gold` or `iron` instead of `redstone`. Then run `/morebees reload`.

The honeycombs that players already have still work, but they do not stack with the new ones. The old honey blocks do not work any more: ask the players to craft them back into honeycombs before the change.

These honey blocks can be placed and taken back. To do the same with your own, write the type of the bee in the item, as the packs do: it is the text `morebees:bee_type`, with a value such as `mythril-bee`. Without it, a block that was placed gives an item that MoreBees does not know.

## Blocks for flowers and mutations

Write the id of the item that places the block. Bees only see blocks. A piece of furniture without any block in the world cannot be a flower.

| Plugin | Works | Does not work |
|--------|-------|---------------|
| Nexo | Note, string and chorus blocks | Furniture |
| Oraxen | Note, string, chorus and shaped blocks, furniture with a barrier | Mushroom blocks, which only old versions of Oraxen have |
| ItemsAdder | Blocks, solid furniture | Furniture that you can walk through |
| CraftEngine | Blocks | Furniture |

A mutation removes the block and does not drop its item. Oraxen furniture that stores items stays in place.

## Let Nexo items be crafted

By default, Nexo refuses its items in every recipe that is not its own. If the honeycomb or the honey block of a bee is a Nexo item, the [recipes of MoreBees](recipes.md#honey) give nothing, and the console says nothing. The centrifuges are not affected.

To allow one item, add this to its file in `plugins/Nexo/items/`. Do it for the honeycomb and for the honey block:

```yaml
fluffy_honeycomb:
  # keep what is already here
  Mechanics:
    misc:
      allow_in_vanilla_recipes: true
```

To allow all of them, change this line in `plugins/Nexo/settings.yml`:

```yaml
Recipes:
  default_allow_in_vanilla_recipes: true
```

Nexo items are then accepted in the recipes of Minecraft too: an item made of `PAPER` can be used as paper. To avoid it, only allow the items that need it.

Restart the server after the change.

## Check the ids

Each plugin loads its items a moment after the start. Then MoreBees reads all the names of `foods`, `flowers` and `blocks`, and the console warns you about the wrong ones.
