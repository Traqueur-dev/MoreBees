# 3D models with ModelEngine or BetterModel

[ModelEngine](https://mythiccraft.io/index.php?resources/) or [BetterModel](https://modrinth.com/plugin/bettermodel) can replace a bee with your own model. MoreBees is built with ModelEngine R4.2.0, and tested with BetterModel 2.2.0 and 3.9.0.

The same MoreBees works with both versions of BetterModel. The one to install depends on your server:

| Server | BetterModel |
|--------|-------------|
| Minecraft 1.21, with Java 21 | 2.2.0 |
| Minecraft 26, with Java 25 | 3.x. The 2.2.0 does not start |

Use one or the other. If the server has both, MoreBees uses ModelEngine, and the console says that BetterModel is ignored.

1. Import your model in the plugin, and give its resource pack to the players. BetterModel reads the `.bbmodel` files of `plugins/BetterModel/models/`.
2. In `config.yml`, add the id of the model to the bee, written as in the plugin. With BetterModel, it is the name of the file without `.bbmodel`:

   ```yaml
   model: redstone_bee
   ```

3. In the same file, set `fly-animation` to the name of the animation in your model. It plays all the time, and it is the same name for all the bees:

   ```yaml
   fly-animation: flying
   ```

4. Run `/morebees reload`.

Babies use the same model at half its size. A bee with a model does not show its `display-name`.

If the model does not exist, you see the bee of Minecraft and the console says which model is missing.
