# Messages

The texts of the plugin are in `plugins/MoreBees/messages.yml`. Change them, then run `/morebees reload`. They can have [MiniMessage](https://docs.papermc.io/adventure/minimessage/format/) colors.

If you remove a line, its default text is used and the console says which one is missing.

| Key | Where you see it | It can use |
|-----|------------------|------------|
| `command-help-title` | First line of `/morebees` | `%plugin%`, `%version%`, `%authors%` |
| `command-syntax` | Each command in `/morebees` | `%usage%`, `%description%` |
| `command-amount-invalid` | The amount is too high for one stack | `%amount%`, `%max-amount%` |
| `reload-command-desc` | Description of `reload` | |
| `reload-success` | After a reload | |
| `egg-command-desc` | Description of `egg` | |
| `egg-command-success` | After `egg` | `%amount%`, `%beetype%`, `%player%` |
| `spawn-command-desc` | Description of `spawn` | |
| `spawn-command-success` | After `spawn` | `%beetype%` |
| `honey-command-desc` | Description of `honey` | |
| `honey-command-success` | After `honey` | `%amount%`, `%beetype%`, `%player%` |
| `machine-command-desc` | Description of `machine` | |
| `machine-command-success` | After `machine` | `%machine%`, `%player%` |
| `tool-command-desc` | Description of `tool` | |
| `tool-command-success` | After `tool` | `%tool%`, `%player%` |
| `upgrade-command-desc` | Description of `upgrade` | |
| `upgrade-command-success` | After `upgrade` | `%upgrade%`, `%player%` |
| `tool-full` | A player clicks a bee with a full tool | `%tool%` |
| `empty-bee-jar` | `%bee%` in an empty jar | |
| `bee-jar-content` | `%bee%` in a jar | `%beetype%` |
| `empty-bee-box` | `%bees%` in an empty box | |
| `bee-box-content` | Each line of `%bees%` in a box | `%beetype%`, `%amount%` |
| `produce-blocks-yes` | `%produce-blocks%` when it is on | |
| `produce-blocks-no` | `%produce-blocks%` when it is off | |

The new descriptions of the commands appear after a restart.
