# Write a hook

A hook lets server owners use the items and blocks of your plugin in the config files of MoreBees, for example as food, flowers or honey.

This one is for a plugin that writes the id of its items in their data:

```java
import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.hooks.ItemProviderHook;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.Map;

public class GemsHook implements ItemProviderHook {

    private final NamespacedKey idKey;
    private final Map<String, ItemStack> items;

    public GemsHook(NamespacedKey idKey, Map<String, ItemStack> items) {
        this.idKey = idKey;
        this.items = items;
    }

    @Override
    public void onEnable(BeePlugin plugin) {
        plugin.getSLF4JLogger().info("Gems hook enabled");
    }

    /** The id of an item, or null if it is not one of yours. */
    @Override
    public String getItemName(ItemStack item) {
        String id = item.getPersistentDataContainer().get(this.idKey, PersistentDataType.STRING);
        return id == null ? null : "gems:" + id;
    }

    /** The id of a block, or null. This plugin has no block. */
    @Override
    public String getBlockName(Block block) {
        return null;
    }

    /** The item of an id, or null if it is not one of yours. */
    @Override
    public ItemStack getItemFromId(String id) {
        ItemStack item = id.startsWith("gems:") ? this.items.get(id.substring("gems:".length())) : null;
        return item == null ? null : item.clone();
    }
}
```

The server owner then writes `gems:ruby` in `config.yml`. Start your ids with the name of your plugin, so that they do not mix with others.

## Register it

Do it in your `onEnable`, once your items exist:

```java
import fr.traqueur.morebees.api.hooks.Hook;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.Map;

public class GemsPlugin extends JavaPlugin {

    private final Map<String, ItemStack> items = new HashMap<>();

    @Override
    public void onEnable() {
        // Create your items here

        if (getServer().getPluginManager().isPluginEnabled("MoreBees")) {
            Hook.register(new GemsHook(new NamespacedKey(this, "id"), this.items));
        }
    }
}
```

Add MoreBees to the `softdepend` of your `plugin.yml`, so that it starts before your plugin. It is not a problem that it reads `config.yml` before your hook exists: it looks for the items one tick later.

If your items load later, call `reloadRecipes()` on `BeePlugin` when they are ready. It also checks the names of the config files again.

## If you have blocks

- `getBlockName` is called for thousands of blocks when a bee looks for a flower. Check the type of the block first, and do not search for entities.
- A mutation replaces the block with air. If yours needs more than that, override `removeBlock`. Return `false` if the block has to stay: the bee does not mutate.

## Limits

With a hook, your ids work in `config.yml`, `breeds.yml` and `upgrades.yml`. For the files of the `recipes/` folder, your plugin also has to add its items to [RecipesAPI](https://github.com/Traqueur-Dev/RecipesAPI).
