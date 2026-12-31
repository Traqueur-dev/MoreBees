# Use the API

The API is on Maven Central from version 1.4.0, and needs Java 21. MoreBees gives the classes at runtime, so do not put them in your jar.

## Add it to your project

Gradle:

```kotlin
repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:1.21.4-R0.1-SNAPSHOT")
    compileOnly("dev.traqueur.morebees:api:1.4.0")
}
```

Maven, with the [Paper repository](https://docs.papermc.io/paper/dev/project-setup/):

```xml
<dependency>
    <groupId>dev.traqueur.morebees</groupId>
    <artifactId>api</artifactId>
    <version>1.4.0</version>
    <scope>provided</scope>
</dependency>
```

And in the `plugin.yml` of your plugin, add:

```yaml
depend: [MoreBees]
```

## First call

This plugin tells players the type of the bee they click:

```java
import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.managers.BeeManager;
import org.bukkit.entity.Bee;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.plugin.java.JavaPlugin;

public class BeeInfoPlugin extends JavaPlugin implements Listener {

    private BeeManager beeManager;

    @Override
    public void onEnable() {
        BeePlugin moreBees = JavaPlugin.getPlugin(BeePlugin.class);
        this.beeManager = moreBees.getManager(BeeManager.class);
        getServer().getPluginManager().registerEvents(this, this);
    }

    @EventHandler
    public void onClick(PlayerInteractEntityEvent event) {
        if (event.getRightClicked() instanceof Bee bee) {
            this.beeManager.getBeeTypeFromEntity(bee)
                    .ifPresent(type -> event.getPlayer().sendMessage(type.type()));
        }
    }
}
```

## What is inside

| From `BeePlugin` | For |
|------------------|-----|
| `getManager(BeeManager.class)` | Read the type of a bee or an egg, spawn a bee |
| `getManager(BeehiveManager.class)` | Read and change the honey and the upgrade of a hive |
| `getManager(ToolsManager.class)` | Jars and boxes |
| `getManager(UpgradesManager.class)` | Read an upgrade item, show its icon |
| `getSettings(GlobalSettings.class)` | The bees and tools of `config.yml` |
| `getSettings(BreedSettings.class)` | The breeds and mutations |
| `getSettings(UpgradeSettings.class)` | The upgrades |
| `getSettings(CentrifugeSettings.class)` | What the honeycombs give in a centrifuge |

The methods are explained in the Javadoc, which your IDE downloads with the API.

Settings are replaced by `/morebees reload`: ask for them each time, do not keep them in a field.

A bee without a type from MoreBees has the type `BeeType.NORMAL`.

## Next

- [Common tasks](api-common-tasks.md)
- [Write a hook](api-write-a-hook.md)
