# MoreBees

A Paper plugin that adds your own bees. Each type has its food, its flowers, its honey and its crafts, and you write it in a config file.

It is inspired by the mod [Resourceful Bees](https://www.curseforge.com/minecraft/mc-mods/resourceful-bees): bees that give resources, honeycombs to put in a centrifuge, and types to breed. Here everything runs on the server, so players join with a normal Minecraft client.

- Bees breed and mutate into other types, with a chance, a biome, a weather or a time of day.
- Centrifuges turn the honeycombs into resources, up to large ones of several blocks.
- Beehive upgrades give more honey or room for more bees.
- A jar and a box catch bees and move them.
- Items and blocks of Nexo, Oraxen, ItemsAdder and CraftEngine work, and ModelEngine or BetterModel gives bees a 3D model.
- An API with events is there for other plugins.

## Requirements

- Paper 1.21.4 or newer, or a server based on it, such as Purpur
- Java 21 or newer
- Internet access the first time the server starts, to download its libraries

There is no other plugin to install.

## Install

1. Download `MoreBees-<version>.jar` from the [releases](https://github.com/Traqueur-dev/MoreBees/releases). Versions up to 1.3.0 have no jar there: take 1.4.0 or newer.
2. Put it in the `plugins/` folder and restart the server.

Then follow the [quick start](docs/quick-start.md): first bee and first harvest.

If you update from 1.3.0 or older, read the [changelog](CHANGELOG.md) first.

## Documentation

[All the guides](docs/README.md), for server owners and for developers.

## Build from source

```
./gradlew build
```

The jar is in the `target/` folder.

## Credits

The idea and much of the gameplay come from [Resourceful Bees](https://www.curseforge.com/minecraft/mc-mods/resourceful-bees). MoreBees is an independent project, not made or supported by its team: please report problems [here](https://github.com/Traqueur-dev/MoreBees/issues), not to them.

## Help

Look at [troubleshooting](docs/troubleshooting.md), then open an [issue](https://github.com/Traqueur-dev/MoreBees/issues).

MoreBees is under the [MIT license](LICENSE).
