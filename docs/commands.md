# Commands and permissions

`/morebees` lists the commands you can use. `/bees`, `/bee` and `/mb` are the same command.

`<...>` is required, `[...]` is optional.

| Command | What it does | Permission |
|---------|--------------|------------|
| `/morebees egg <player> <type> [amount]` | Gives spawn eggs | `morebees.command.egg` |
| `/morebees spawn <type> [baby] [nectar]` | Spawns a bee where you are. `baby` and `nectar` are `true` or `false` | `morebees.command.spawn` |
| `/morebees honey <player> <type> <block> [amount]` | Gives honeycombs, or honey blocks when `block` is `true` | `morebees.command.honey` |
| `/morebees machine <player> <machine>` | Gives a [machine](centrifuges.md) | `morebees.command.machine` |
| `/morebees tool <player> <tool>` | Gives a `BEE_JAR` or a `BEE_BOX` | `morebees.command.tool` |
| `/morebees upgrade <player> <upgrade>` | Gives a beehive upgrade | `morebees.command.upgrade` |
| `/morebees reload` | Reads the config files again | `morebees.command.reload` |

Operators have all the permissions. Players do not need any to use bees, hives and tools.

`morebees.command.help` shows `/morebees`. It comes with each of the other permissions. If your permission plugin does not follow `plugin.yml`, give it too.
