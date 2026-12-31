package fr.traqueur.morebees.hooks.models;

import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.hooks.Hook;
import fr.traqueur.morebees.api.models.BeeType;
import fr.traqueur.morebees.api.serialization.Keys;
import fr.traqueur.morebees.api.serialization.datas.BeeTypeDataType;
import fr.traqueur.morebees.api.settings.GlobalSettings;
import org.bukkit.entity.Bee;

/**
 * A plugin that gives a 3D model to the bees. Only one is used at a time, see {@link fr.traqueur.morebees.hooks.Hooks#models()}.
 */
public abstract class ModelHook implements Hook {

    private static final float BABY_SCALE = 0.5f;

    private final String name;
    private BeePlugin plugin;
    private BeeGrowWatcher beeGrowWatcher;

    protected ModelHook(String name) {
        this.name = name;
    }

    @Override
    public void onEnable(BeePlugin plugin) {
        this.plugin = plugin;
        this.beeGrowWatcher = new BeeGrowWatcher(this);
        plugin.getServer().getScheduler().runTaskTimer(plugin, this.beeGrowWatcher, 20L, 100L);
        plugin.getSLF4JLogger().info("{} hook enabled successfully!", this.name);
    }

    public String name() {
        return this.name;
    }

    public boolean overrideModel(Bee entity, BeeType beeType) {
        if (beeType.model() == null || !this.isLoaded()) {
            return false;
        }
        if (!this.exists(beeType.model())) {
            this.plugin.getSLF4JLogger().warn("The model {} does not exist, skipping model override for entity {}", beeType.model(), entity.getUniqueId());
            return false;
        }

        String animation = this.plugin.getSettings(GlobalSettings.class).flyAnimation();
        if (!this.show(entity, beeType.model(), animation, entity.isAdult() ? 1f : BABY_SCALE)) {
            this.plugin.getSLF4JLogger().warn("Failed to play animation {} for model {} on entity {}", animation, beeType.model(), entity.getUniqueId());
        }
        if (!entity.isAdult()) {
            this.beeGrowWatcher.track(entity);
        }
        return true;
    }

    void grow(Bee entity) {
        Keys.BEE_TYPE.get(entity.getPersistentDataContainer(), BeeTypeDataType.INSTANCE)
                .map(BeeType::model)
                .ifPresent(model -> this.scale(entity, model, 1f));
    }

    /**
     * Tells whether the bee has to be invisible under its model, or if the other plugin hides it.
     */
    public abstract boolean needsInvisibleBee();

    /**
     * Removes the model given by this hook, and no other.
     */
    public abstract void removeModel(Bee entity);

    /**
     * Before that, a model that is not there yet would look like a mistake. The hook patches the bees again once it is true.
     */
    protected boolean isLoaded() {
        return true;
    }

    protected abstract boolean exists(String model);

    /**
     * Returns false when the model has no such animation. The model is shown anyway.
     */
    protected abstract boolean show(Bee entity, String model, String animation, float scale);

    protected abstract void scale(Bee entity, String model, float scale);
}
