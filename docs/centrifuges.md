# Centrifuges

A centrifuge turns honeycombs into the resource of their bee. The plugin comes with three:

| Machine | Honeycombs at once | Time for one | Honeycombs per coal |
|---------|--------------------|--------------|---------------------|
| `centrifuge` | 1 | 10 seconds | 8 |
| `large-centrifuge` | 3 | 2.5 seconds | 32 |
| `elite-centrifuge` | 6 | 1.25 seconds | 64 |

## Get one

- `centrifuge`: a grindstone in the middle of a crafting table, a honeycomb above, redstone below, and 6 iron ingots on the left and right.
- `large-centrifuge`: a centrifuge with an iron block on each of its four sides.
- `elite-centrifuge`: a large centrifuge with a gold block on each of its four sides.

Or use the command:

```
/morebees machine <player> centrifuge
```

## Use it

1. Place it and click it.
2. Put honeycombs or honey blocks on the left, and coal or charcoal in the fuel slot. A shift-click finds the right slot.
3. Take the results on the right.

Each honeycomb gives the `additional` item of its bee. It can also give a normal honeycomb, 20% of the time, and a honey bottle, 25% of the time. The honey bottle needs a glass bottle in the bottle slot, which is only used when the honey comes out.

A honey block counts as 4 honeycombs: it takes 4 times longer and gives 4 times as much.

Hoppers put honeycombs, coal and bottles in their slots, and a hopper below takes the results. When the results are full, the machine waits.

## Build a large one

The large and the elite centrifuges need blocks around them: 3 wide, 3 deep and 4 high, with the machine in the middle of the front, on the second row. It is full: 35 blocks of iron, or of gold for the elite.

Place the machine and click it: it shows you the blocks that are missing. Once it is complete, you can click any of its blocks to open it, and put hoppers on any of them.

When the last block is placed, particles and a sound show that the machine is complete. To turn them off, add `effect: false` under `structure:` in the file of the machine.

If a block is broken, the machine waits and keeps what is inside. Two machines side by side can share a wall. A click on this wall opens the nearest one.

## Give them their own look

The [example packs](../examples/item-plugins) have a texture for the three machines, their [menus](#give-them-a-menu-like-minecraft), and an iron and a gold casing to build the large ones. Once a large one is complete, it looks like a single big machine. They also have the frames of the [beehive upgrades](beehive-upgrades.md#change-how-it-looks-on-the-hive), and a [bee jar and a bee box](catch-bees.md#give-them-their-own-look) that show the bees inside. The honeycombs and the honey blocks of the five bees [have their textures too](custom-items.md#the-honeycombs-of-the-example-packs). There is one for Nexo, one for Oraxen, one for ItemsAdder and one for CraftEngine. The one for Oraxen needs Oraxen 1.221.0 or newer. A resource pack alone cannot do it: it would change every iron block of the world.

![The centrifuge, the two casings and the two large centrifuges once they are complete](../examples/item-plugins/preview.png)

1. Start the server once with MoreBees and the other plugin, so that they create their files, then stop it.
2. Download `MoreBees-<plugin>-pack-<version>.zip` from the [release](https://github.com/Traqueur-dev/MoreBees/releases) of your version, and copy its folder `plugins` over the one of your server. It replaces `MoreBees/upgrades.yml` and the three files of `MoreBees/machines/`: if you changed them, only copy the lines `block:`, `model:` and `C:` and the part `menu:` of the machines, and `material:` and `display:` of the upgrades.
3. For the bee jar and the bee box, change two lines of `MoreBees/config.yml`. The pack does not have this file, because it also holds your bees:

   ```yaml
   bee-box:
     material: morebees:bee_box # with Nexo or Oraxen: bee_box
     # keep the other lines
   bee-jar:
     material: morebees:bee_jar # with Nexo or Oraxen: bee_jar
     # keep the other lines
   ```
4. Start the server. With CraftEngine, then run `/ce reload all`: it does not update its resource pack on its own. If the players do not see the textures, look at how the other plugin sends its resource pack. With Oraxen, the blocks use the variations 350 to 359 of the note block: if one of yours has the same number, change it in `Oraxen/items/morebees.yml`.

The machines already placed on the old blocks stop: take them back before. 4 iron or gold blocks in a square give 4 casings.

The line `model:` under `structure:` shows the big machine over the blocks. Remove it to keep the look of the blocks, or if the players can refuse the resource pack: without it, they see a pink and black cube. The [Ingenia documentation](https://github.com/Traqueur-dev/Ingenia/blob/main/docs/machines.md#one-model-for-the-whole-structure) explains how to draw your own model.

## Give them a menu like Minecraft

With a resource pack, the glass panes disappear and the arrow fills up while the machine works:

![The menus of the three centrifuges](../examples/menu-resource-pack/preview.png)

The packs for Nexo, Oraxen, ItemsAdder and CraftEngine already have these menus. Without these plugins:

1. Download `MoreBees-Menus-pack-<version>.zip` from the [release](https://github.com/Traqueur-dev/MoreBees/releases) of your version, and give this resource pack to the players. They need it: without it, they see strange characters in the title and a pink and black square instead of the arrow.
2. Copy the three files of the folder `machines` of the zip over the ones of `plugins/MoreBees/machines/`. If you changed yours, only copy the part `menu:`.
3. Run `/morebees reload`. The machines already placed change too, and keep what is inside.

To draw your own menu:

- **The slots** are an image of 162 pixels by 18 for each row, in `textures/gui/`. In the title, `(1)` shows the one of `centrifuge`, `(2)` of `large-centrifuge` and `(3)` of `elite-centrifuge`. When you move a letter of `layout`, move its slot in the image too.
- **The arrow** is an image in `textures/item/`, with the empty arrow and the full one. `custom-model-data: 0` counts from 0 to 100 with the progress, and the file in `items/` chooses the model to show.
- **With a pack made for `custom_model_data` only**, remove `model` and choose where it starts: `arrow: { custom-model-data: 1000 }` is a normal arrow that goes from 1000 to 1100.
- **With the items of another plugin**, give them from empty to full: `arrow: { item: ["nexo:arrow_0", "nexo:arrow_1", "nexo:arrow_2"] }`.

## Change what the honeycombs give

This is in `plugins/MoreBees/centrifuge.yml`:

```yaml
comb-crafting: false

by-products:
  - item:
      material: HONEYCOMB
    chance: 0.2
  - item:
      material: HONEY_BOTTLE
    chance: 0.25
    consumes: bottle

bees:
  - bee: diamond-bee
    chance: 0.5
    time: 2.0
    by-products:
      - item:
          material: COAL
        chance: 0.1
      - item:
          material: DIAMOND
        chance: 0.05
```

Here a diamond honeycomb gives its diamond ore half of the time, and takes twice as long. It can also give coal and a diamond, which the other honeycombs do not.

A bee can give as many items as you want: its `additional` item, its own `by-products`, and the `by-products` of every honeycomb. Each one has its own chance. [Custom items](custom-items.md) work too.

| Key | Required | What it does |
|-----|----------|--------------|
| `comb-crafting` | yes | `true`: a honeycomb also becomes its item in a crafting grid, without a centrifuge |
| `by-products` | yes | What any honeycomb can also give. It can be empty: `[]` |
| `by-products.item` | yes | The [item](config-files.md#items) |
| `by-products.chance` | no | From `0.0` to `1.0`. Without it, always |
| `by-products.consumes` | no | The name of a slot of the machine that gives one item in exchange. Without this slot or this item, nothing comes out |
| `bees` | no | The bees that are different |
| `bees.bee` | yes | The type of the bee |
| `bees.chance` | no | The chance to get its item, from `0.0` to `1.0`. Without it, always |
| `bees.time` | no | `2.0` takes twice as long. Without it, `1.0` |
| `bees.by-products` | no | What its honeycombs can also give, written like `by-products` |

## Change a machine, or add one

Each file of `plugins/MoreBees/machines/` is a machine, and its name is the name of the file. Change its block, its menu, its fuel or the blocks around it, then run `/morebees reload`. The machines already placed follow, and keep what is inside.

Two options are for the centrifuges:

```yaml
processor: combs
options:
  ticks: 200        # for one honeycomb, 20 ticks are 1 second
  bonus-chance: 0.1 # 10% of the time, the item of the bee comes twice
```

The block can be almost any block, or a [custom one](custom-items.md), such as `nexo:my_centrifuge`. A block that has its own content, such as a furnace, or that falls, such as sand, is refused, and the console says why. An ordinary block of the same kind stays ordinary: only the one of the plugin is a machine.

The [Ingenia documentation](https://github.com/Traqueur-dev/Ingenia/blob/main/docs/files.md) explains every key, with the title that shows the progress and the machines with your own recipes.

If you remove the file of a machine, those already placed stop and keep what is inside until you put it back. Also delete its file in the `recipes/` folder. To let players craft yours, [add a recipe](recipes.md) with the result `"morebees:<name of the file>"`.
