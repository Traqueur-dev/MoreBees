# Catch and move bees

| Tool | Bees | Recipe |
|------|------|--------|
| Bee jar | 1 | 6 glass panes: one at the top, two on the sides, three at the bottom |
| Bee box | 10 | A honeycomb in the middle of 8 planks |

Or use the command, with `BEE_JAR` or `BEE_BOX`:

```
/morebees tool <player> BEE_BOX
```

## Use them

| Click | What happens |
|-------|--------------|
| Right-click a bee | The bee goes in the tool |
| Right-click a block, or the air | One bee comes out |
| Sneak and right-click | All the bees come out |

The bee keeps its type, its name, its nectar, and whether it is a baby. It does not keep its health or its hive.

## Change them

The items are `bee-jar` and `bee-box` in `config.yml`, and `bee-box-size` is the size of the box. For example, a bigger box that looks like a chest:

```yaml
bee-box:
  material: CHEST
  name: "<gold>Bee box"
  lore:
    - "%bees%"
bee-box-size: 20

bee-jar:
  material: GLASS_BOTTLE
  name: "<aqua>Bee jar"
  lore:
    - "%bee%"
```

Keep `%bees%` and `%bee%` in the lore: they show the bees inside.

## Give them their own look

With a resource pack, the jar shows the bee inside, in the color of its species, and the first three bees of a box look out of it:

![An empty jar, the jars of the five bees of the plugin, and a box with 0, 1, 2 and 3 bees](../examples/tool-resource-pack/preview.png)

With Nexo, Oraxen, ItemsAdder or CraftEngine:

1. Install the [pack made for your plugin](centrifuges.md#give-them-their-own-look).
2. In `config.yml`, only change the line `material:` of the two tools, and keep the other lines:

   ```yaml
   bee-box:
     material: morebees:bee_box
   bee-jar:
     material: morebees:bee_jar
   ```

   With Nexo or Oraxen, write `bee_box` and `bee_jar`, without `morebees:`.
3. Run `/morebees reload`.

Without these plugins:

1. Download `MoreBees-Tools-pack-<version>.zip` from the [release](https://github.com/Traqueur-dev/MoreBees/releases) of your version, and give this resource pack to the players.
2. In `config.yml`, add `model-id` to the two tools, and keep the other lines:

   ```yaml
   bee-box:
     material: PAPER
     model-id: 1002
   bee-jar:
     material: GLASS_BOTTLE
     model-id: 1001
   ```
3. Run `/morebees reload`.

The tools that players already have keep their old item, and do not stack with the new ones.

### The color of a bee

It is the first color of its `display-name`. To choose another one, add `color` to the bee in `config.yml`:

```yaml
  - type: iron-bee
    display-name: <gray>Iron Bee
    color: "#D8D8D8"
```

Keep the quotes: without them, `#` starts a comment.

### Draw your own

The plugin writes the bees in the `custom_model_data` of the item, in the order they came in. For the first bee, the index is `0`:

| List | What is inside |
|------|----------------|
| `flags` | `true` for each bee |
| `colors` | The color of each bee |
| `strings` | The type of each bee, such as `morebees:iron-bee` |
| `floats` | The `model-id`, or what the plugin of the item writes there |

The packs look at `flags` to choose the model, and give `colors` to one gray bee: a new bee needs no new image. With `strings`, a bee can have its own image.
