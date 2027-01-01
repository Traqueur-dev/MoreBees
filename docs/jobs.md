# Pay players with Jobs

With [Jobs](https://www.zrips.net/jobs/), players are paid for each honeycomb they harvest with shears. A honey block counts as 4. Bottles and dispensers pay nothing.

Add the honeycombs to the `Collect` part of a job:

```yaml
Collect:
  redstone-bee_honeycomb:
    income: 2.0
    experience: 2.0
  honeycomb:
    income: 1.0
    experience: 1.0
```

- `redstone-bee_honeycomb` is the type of the bee, then `_honeycomb`.
- `honeycomb` is for normal bees, and for every bee without its own line.

## Names that Jobs refuses

Jobs only takes the name of a bee when the part before the first `-` is a Minecraft item. `redstone-bee`, `emerald-bee` and `diamond-bee` work. `gold-bee`, `iron-bee` and `ruby-bee` do not, and the console says `invalid Collect type property`.

Do not add a line for these bees: they are paid as `honeycomb`.
