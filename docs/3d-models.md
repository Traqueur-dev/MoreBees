# 3D models with ModelEngine

[ModelEngine](https://mythiccraft.io/index.php?resources/) can replace a bee with your own model. MoreBees is built with ModelEngine R4.2.0.

1. Import your model in ModelEngine, and give its resource pack to the players.
2. In `config.yml`, add the id of the model to the bee, written as in ModelEngine:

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
