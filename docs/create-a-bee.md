# Create a bee

In this guide you add an amethyst bee. It feeds on amethyst shards, looks for amethyst blocks, and gives honeycombs that a centrifuge turns into shards.

You need MoreBees on your server, and to be an operator.

## 1. Add it to the config

Open `plugins/MoreBees/config.yml` and add this at the end of the `bees` list, before `bee-box`:

```yaml
  - type: amethyst-bee
    display-name: "<light_purple>Amethyst Bee"
    foods:
      - AMETHYST_SHARD
    flowers:
      - AMETHYST_BLOCK
    product:
      honey:
        material: HONEYCOMB
        name: "<light_purple>Amethyst Honeycomb"
      honey-block:
        material: HONEYCOMB_BLOCK
        name: "<light_purple>Amethyst Honeycomb Block"
      additional:
        material: AMETHYST_SHARD
```

Every line of this example is required, except the two `name` lines.

| Line | What it does |
|------|--------------|
| `type` | The id of the bee, used in commands and in the other files. Do not change it later: the bees already in your world would not follow |
| `display-name` | The name above the bee, with [MiniMessage](https://docs.papermc.io/adventure/minimessage/format/) colors |
| `foods` | The items that make it breed and grow |
| `flowers` | The blocks where it takes its nectar |
| `honey` | The honeycomb you harvest |
| `honey-block` | What four honeycombs become |
| `additional` | What one honeycomb gives in a [centrifuge](centrifuges.md) |

Items and blocks use the [names of Bukkit](https://jd.papermc.io/paper/1.21.4/org/bukkit/Material.html), in capitals. Items of Nexo, Oraxen, ItemsAdder and CraftEngine [work too](custom-items.md).

## 2. Load it

Run `/morebees reload`. If you made a mistake, the message gives the file and the line, and nothing changes until you fix it. A wrong item or block name is only shown in the console.

## 3. Get your first bee

```
/morebees egg <player> amethyst-bee
```

Use the egg on the ground, near a hive and an amethyst block. The bee sees flowers up to 10 blocks away, and 5 blocks up or down.

## 4. Harvest

The bee takes nectar from the amethyst block and brings it to the hive. With one bee, the hive takes about 10 minutes to fill up. When honey drips from it, use **shears** on the hive. A bottle gives normal honey, and the amethyst honeycombs are lost.

Put one amethyst honeycomb in a [centrifuge](centrifuges.md) to get a shard.

## Next

- Get this bee without a command: [breeding and mutations](breeding-and-mutations.md)
- Harvest more: [beehive upgrades](beehive-upgrades.md)
- Give it a 3D model: [ModelEngine or BetterModel](3d-models.md)
- See every option of a bee: [configuration files](config-files.md#bees)
