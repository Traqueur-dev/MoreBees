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

The bee keeps its type, its nectar, and whether it is a baby. It does not keep a name given with a name tag, its health or its hive.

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
