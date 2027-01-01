# Changelog

The changes of MoreBees that matter to a server or to a plugin that uses the API.

## 1.4.0

### Before you update

- **Minecraft 1.21.4 or newer is required.** Older servers refuse to load the plugin.
- **Recipe files have a new format.** Old files are refused, with a message that names the file. If you never changed them, delete the `recipes/` folder and restart: MoreBees creates it again. If you did, rewrite them with the [recipe documentation](https://github.com/Traqueur-dev/MoreBees/blob/main/docs/recipes.md#files-from-morebees-13-or-older).
- **Honeycombs no longer become their resource in a crafting grid.** They go in a [centrifuge](https://github.com/Traqueur-dev/MoreBees/blob/main/docs/centrifuges.md). To keep the craft, set `comb-crafting: true` in the new `centrifuge.yml`.
- The first harvest of an old hive can be big: it gives once all the honeycombs that were never removed from it.
- Players have to unlock the recipes again in the recipe book. It happens on its own, as soon as they have one of the ingredients.
- Bee type and upgrade ids used in commands can only contain letters, digits and `_ - . +`.
- If your permission plugin ignores the child permissions of `plugin.yml`, also give `morebees.command.help` to the players who use a subcommand.
- Debug messages are in `logs/latest.log`, no longer in the console.
- Mushroom blocks from old versions of Oraxen are not found any more.

### Added

- Centrifuges: three machines that turn honeycombs into the resource of their bee, with a chance to also get wax and honey. The two largest are built with several blocks. Their block, menu, fuel, speed and chances are in the config. [Example packs](https://github.com/Traqueur-dev/MoreBees/blob/main/docs/centrifuges.md#give-them-their-own-look) for Nexo, Oraxen, ItemsAdder and CraftEngine give them their own textures, and also have the frames of the upgrades.
- Particles and a sound show that a large centrifuge is complete. With the example packs, it then looks like a single big machine.
- The example packs give the centrifuges a menu in the style of Minecraft, with an arrow that fills up. [Another pack](https://github.com/Traqueur-dev/MoreBees/blob/main/docs/centrifuges.md#give-them-a-menu-like-minecraft) has this menu alone, without any other plugin.
- With these packs, the [bee jar and the bee box](https://github.com/Traqueur-dev/MoreBees/blob/main/docs/catch-bees.md#give-them-their-own-look) show the bees inside, in the color of their species. Another pack does it without any other plugin. A bee can have its own `color` in `config.yml`.
- The honeycombs and the honey blocks of the five bees have [their own textures](https://github.com/Traqueur-dev/MoreBees/blob/main/docs/custom-items.md#the-honeycombs-of-the-example-packs) in the packs for Nexo, Oraxen, ItemsAdder and CraftEngine. These honey blocks can be placed and taken back.
- The packs are ready to download, as zip files next to the plugin in the [release](https://github.com/Traqueur-dev/MoreBees/releases/tag/v1.4.0).
- `honey-crafting: false` in `config.yml` turns off the recipes between honeycombs and honey blocks, to write them with another plugin.
- CraftEngine hook: its items and blocks work everywhere the ones of Nexo do.
- BetterModel hook: it gives 3D models to the bees, as ModelEngine does. Only one of the two is used.
- Jobs hook: players are paid when they harvest honeycombs.
- Mutations can have a `chance`. Breeds and mutations can have `conditions`: biomes, weather and time.
- Players can get their first custom bee without a command: a wild bee with nectar gives a redstone bee above redstone ore. For an existing server, add this [mutation](https://github.com/Traqueur-dev/MoreBees/blob/main/docs/breeding-and-mutations.md) to `breeds.yml`.
- A bee can give several items in a centrifuge: `by-products` in its part of `centrifuge.yml`, each with its chance.
- WorldGuard flag `bee-mutation`, to forbid mutations in a region.
- The client completes and checks the arguments of the commands.
- Oraxen string, chorus and shaped blocks and furniture, and ItemsAdder furniture, can be flowers and mutation blocks.
- A mistake in a config file is reported with its line and its field.
- A wrong item or block name in `foods`, `flowers` or `blocks` is reported in the console, with the closest name.
- Upgrades can have a `display`: the size and the place of their item on the hive. With the [example resource pack](https://github.com/Traqueur-dev/MoreBees/blob/main/docs/beehive-upgrades.md#change-how-it-looks-on-the-hive), an upgrade becomes a frame on the front of the hive.

### Changed

- Bees look for flowers like vanilla bees: the nearest one they have a way to. Bees without a flower no longer slow the server down.
- A bee type or an upgrade removed from the config is kept on the bees and hives. It works again when it is back in the files.
- `/morebees reload` applies the settings files together, or none of them if one has a mistake.
- A message missing from `messages.yml` uses its default text, and the other messages are kept.
- One mistake in a bee, a recipe or a hook no longer stops the whole plugin.
- Honey blocks can be crafted anywhere in the grid, and in the inventory.
- A bee can mutate with one block of air between it and the block, so it is easier to guide it there with its food.
- An explosion or a fire drops the upgrade of a hive.
- One click does one thing: sneaking with shears on an upgraded hive takes the upgrade off, without a harvest.
- Most libraries are now inside the plugin. Only one is still downloaded the first time.
- `debug` is off by default.
- The [documentation](https://github.com/Traqueur-dev/MoreBees/blob/main/docs/README.md) is rewritten, with one page per task.

### Fixed

- A harvest did not remove the honeycombs from the hive, so the next one gave them again.
- With custom items made of the same material, one honeycomb was crafted into four honeycombs.
- Other plugins can refuse a click, a spawn or a mutation, and nothing is lost.
- With a recent version of Oraxen, bees were removed from the world.
- Catching a bee with stacked jars or boxes copied it into the whole stack.
- A bee lost its name tag in a jar or a box.
- A bee jar was turned into a water or honey bottle, and its bees were lost.
- Bottles and dispensers did not empty the stored honeycombs.
- Leads and name tags did not work on bees, and names given by players were replaced.
- Food was used even when it had no effect on the bee.
- Feeding a bee looks like Minecraft: hearts above an adult, green particles around a baby, and the arm of the player moves.
- A mutation could destroy a chest with its items.
- A bee nest broken without Silk Touch lost its upgrade.
- Upgrade icons were duplicated, or did not face with the hive.
- Tools and upgrades could be used in the recipes of Minecraft: a jar as a bottle, an upgrade as an ingot.
- Honeycombs made before a change of name or lore did not work in recipes.
- The recipes were only in the recipe book once crafted. Now a player unlocks a recipe with the first of its ingredients, as in Minecraft.
- The recipe book showed the custom items as ordinary ones, and a click on a recipe could move the honeycomb of another bee.

### For developers

- Compile your plugin again: some methods and records have changed, see below.
- The API is on Maven Central: `dev.traqueur.morebees:api`. See the [API documentation](https://github.com/Traqueur-dev/MoreBees/blob/main/docs/api-getting-started.md).
- `getRecipesAPI()` and `getCommandManager()` use RecipesAPI 4 and CommandsAPI 6.
- `fr.traqueur.morebees.api.Logger` is removed. Use the logger of your plugin.
- New cancellable events: `BeeMutateEvent`, `BeeBreedEvent`, `BeehiveHarvestEvent`, `BeeCatchEvent` and `BeeReleaseEvent`. See the [list](https://github.com/Traqueur-dev/MoreBees/blob/main/docs/api-common-tasks.md#listen-to-events).
- New `ItemProviderHook#removeBlock`, to remove a custom block through its own plugin.
- `BeeManager#spawnBee` returns whether the bee was spawned, and `BeeManager#computeChildType` needs a location.
- `BeeType` has a `color`, and `BeeType#tint` gives the color to show. `Tool#show` writes the bees on an item, in its lore and in its `custom_model_data`.
- `BeeData` has a `name`, and `BeeManager#spawnBee` takes a `BeeData` to spawn a bee with it.
- `Breed` and `Mutation` have `conditions`, and `Mutation` has a `chance`.
- `Upgrade` has a `display`. The constructor without it still works.
