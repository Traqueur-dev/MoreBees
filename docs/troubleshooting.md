# Troubleshooting

Look at the console first. MoreBees writes there the names, files and recipes that are wrong.

## The plugin does not start

| The console says | What to do |
|------------------|------------|
| `Could not load config.yml` or another file, with a line | Fix this line. Often a required key is missing, or the spaces before a key are wrong |
| An error about a library it cannot download | The server needs internet access the first time. Check it, then restart |
| The plugin needs a newer version of the server | MoreBees needs Paper 1.21.4 or newer |

`/plugins` shows MoreBees in green when it runs.

## My bee does not go to its flower

- The flower is in the `flowers` of **this** bee. Custom bees do not use normal flowers unless you list them.
- It is less than 10 blocks away, and 5 blocks up or down.
- The bee has a way to it. A flower behind glass does not count. Once you open the way, the bee can take 30 seconds to try again.
- The bee is not angry.
- The bee does not carry nectar already. It has to bring it to a hive first.
- It is day and it does not rain, if the bee has a hive.
- The console does not say that the name of the block is unknown.

The [interactive page](https://traqueur-dev.github.io/MoreBees/how-bees-find-flowers.html) shows how a bee searches.

## I harvest and get normal honey

Use **shears** on the full hive. A bottle gives normal honey and empties the hive.

## My bees do not breed

- Use one of the `foods` of the bee, not a flower.
- Both bees are adults, and had no baby in the last 5 minutes.
- The baby has the wrong type? Check the `chance` in `breeds.yml`: when it fails, the baby takes the type of a parent.

## My bee does not mutate

- It carries nectar: its back is covered with white dots.
- It flies just above the block, with at most one block of air between them. It does not look for the block: [guide it with its food](breeding-and-mutations.md#mutations).
- The `conditions` are met, and the `chance` did not fail. After a failure, it needs a new flower.
- The block is not a chest or another block with items inside.
- No plugin protects the region. In WorldGuard, look at the flag `bee-mutation`.

## My honeycombs do not craft into a block

- They come from a hive or from `/morebees honey`. The same item taken from the menu of Nexo or of another plugin is not the honeycomb of a bee.
- They are all from the same type of bee.
- If they are Nexo items, [allow them in the recipes](custom-items.md#let-nexo-items-be-crafted).

## I cannot craft the resource from a honeycomb

It comes from a [centrifuge](centrifuges.md). To have the craft too, set `comb-crafting: true` in `centrifuge.yml`.

## My centrifuge does not work

- It has fuel, and room for the results.
- A large one is complete: click it to see the missing blocks.
- Its honeycomb comes from a bee of MoreBees. A normal honeycomb gives nothing.
- The console does not say `Machine not loaded`.

## The upgrade does not go on the hive

Click the **front**, the side with the hole. The item has to come from the command or from a recipe of the plugin: a normal ingot does nothing.

## A custom item is not found

See [how to write the ids](custom-items.md). The config files use the id alone, and recipe files need the name of the plugin before it. If you just added the item, reload its plugin, then run `/morebees reload`. If it is still not found, restart the server.

## The 3D model does not show

- The `model` of the bee is the id of the model in ModelEngine or BetterModel.
- Players have the resource pack of this plugin.
- The server does not have both ModelEngine and BetterModel: only ModelEngine is used.
- The console names the models and animations that do not exist.

## My crafting recipe is missing

Look for its file name in the console. Files from MoreBees 1.3 or older [have to be written again](recipes.md#files-from-morebees-13-or-older).

## Still stuck

Set `debug: true` in `config.yml`, run `/morebees reload` and do it again. Then open an [issue](https://github.com/Traqueur-dev/MoreBees/issues) with `logs/latest.log`, your config files, and what you did.
