# Common tasks with the API

Each example is a complete class. [Use the API](api-getting-started.md) shows how to add MoreBees to your project.

## Spawn a bee

```java
import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.managers.BeeManager;
import fr.traqueur.morebees.api.settings.GlobalSettings;
import org.bukkit.Location;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;

public class BeeSpawner {

    private final BeePlugin moreBees;

    public BeeSpawner(BeePlugin moreBees) {
        this.moreBees = moreBees;
    }

    /** Returns false if the type does not exist, or if a plugin refused the bee. */
    public boolean spawn(Location location, String type) {
        BeeManager bees = this.moreBees.getManager(BeeManager.class);
        return this.moreBees.getSettings(GlobalSettings.class).getBeeType(type)
                .map(beeType -> bees.spawnBee(location, beeType, SpawnReason.CUSTOM, false, false))
                .orElse(false);
    }
}
```

The last two values are `baby` and `nectar`.

## Give items

`BeeType` makes the items of a bee, and `Tool` the jar and the box.

```java
import fr.traqueur.morebees.api.models.BeeType;
import fr.traqueur.morebees.api.models.Tool;
import org.bukkit.entity.Player;

import java.util.List;

public class BeeStarterKit {

    public void give(Player player, BeeType type) {
        player.give(
                type.egg(),
                type.honey(8, false), // 8 honeycombs
                type.honey(1, true),  // 1 honey block
                Tool.BEE_JAR.itemStack(List.of())
        );
    }
}
```

For `BeeType.NORMAL`, these are the items of Minecraft. A type that was removed from `config.yml` has no honey: check `isUnknown()` first if the type comes from an old bee or hive.

## Read and change a hive

```java
import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.managers.BeehiveManager;
import fr.traqueur.morebees.api.models.BeeType;
import org.bukkit.block.Block;

public class HiveHoney {

    private final BeehiveManager hives;

    public HiveHoney(BeePlugin moreBees) {
        this.hives = moreBees.getManager(BeehiveManager.class);
    }

    public int count(Block hive, BeeType type) {
        return this.hives.getBeehiveFromBlock(hive.getState())
                .map(beehive -> beehive.getHoneyCombCount(type))
                .orElse(0);
    }

    public void add(Block hive, BeeType type, int amount) {
        this.hives.editBeehive(hive, beehive -> beehive.addHoney(type, amount));
    }
}
```

What you get from `getBeehiveFromBlock` is a copy. Use `editBeehive` to change the hive. This changes what the next harvest gives, not how full the hive looks.

## Listen to events

They are in `fr.traqueur.morebees.api.events`, and you can cancel all of them.

| Event | Called when | If you cancel it |
|-------|-------------|------------------|
| `BeeBreedEvent` | Two bees have a baby. `setChildType` changes its type | There is no baby |
| `BeeMutateEvent` | A bee is about to mutate above a block | The block and the nectar stay |
| `BeehiveHarvestEvent` | A player or a dispenser shears a full hive. You can change `getDrops()` | The hive keeps its honey |
| `BeeCatchEvent` | A player catches a bee | The bee stays in the world |
| `BeeReleaseEvent` | A player releases a bee, once for each bee | The bee stays in the tool |

`BeehiveHarvestEvent#getPlayer` is null for a dispenser.

This listener doubles the harvest in one world:

```java
import fr.traqueur.morebees.api.events.BeehiveHarvestEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class DoubleHarvest implements Listener {

    @EventHandler(ignoreCancelled = true)
    public void onHarvest(BeehiveHarvestEvent event) {
        if (event.getBlock().getWorld().getName().equals("event")) {
            event.getDrops().replaceAll((type, amount) -> amount * 2);
        }
    }
}
```

## Take a bee out of a tool

`releaseBee` only removes the bee from the item. Spawn it yourself, or it is lost:

```java
import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.managers.BeeManager;
import fr.traqueur.morebees.api.managers.ToolsManager;
import fr.traqueur.morebees.api.models.BeeData;
import org.bukkit.Location;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.bukkit.inventory.ItemStack;

public class ToolEmptier {

    private final BeePlugin moreBees;

    public ToolEmptier(BeePlugin moreBees) {
        this.moreBees = moreBees;
    }

    public void empty(ItemStack tool, Location location) {
        BeeManager bees = this.moreBees.getManager(BeeManager.class);
        for (BeeData bee : this.moreBees.getManager(ToolsManager.class).releaseBee(tool, true)) {
            bees.spawnBee(location, bee.type(), SpawnReason.CUSTOM, !bee.isAdult(), bee.hasNectar());
        }
    }
}
```

`releaseBee` and `catchBee` do not call the events: only the clicks of players do.
