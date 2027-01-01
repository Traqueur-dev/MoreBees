package fr.traqueur.morebees.hooks.models;

import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.managers.BeeManager;
import fr.traqueur.morebees.api.serialization.Keys;
import kr.toxicity.model.api.BetterModel;
import kr.toxicity.model.api.BetterModelPlatform;
import kr.toxicity.model.api.animation.AnimationIterator;
import kr.toxicity.model.api.animation.AnimationModifier;
import kr.toxicity.model.api.bukkit.event.BukkitEventApplication;
import kr.toxicity.model.api.bukkit.platform.BukkitAdapter;
import kr.toxicity.model.api.event.PluginEndReloadEvent;
import kr.toxicity.model.api.tracker.EntityTracker;
import kr.toxicity.model.api.tracker.ModelScaler;
import kr.toxicity.model.api.util.PackUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Bee;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

public class BetterModelHook extends ModelHook {

    private static final AnimationModifier FLY = new AnimationModifier(6, 6, AnimationIterator.Type.LOOP);

    private volatile boolean loaded;

    public BetterModelHook() {
        super("BetterModel");
    }

    @Override
    public void onEnable(BeePlugin plugin) {
        this.loaded = !BetterModel.models().isEmpty();
        // Its models are read after our startup, and its reload stops the animations. It can come from another thread
        BetterModel.eventBus().subscribe(BukkitEventApplication.of(plugin), PluginEndReloadEvent.class, event -> {
            if (event.result() instanceof BetterModelPlatform.ReloadResult.Success) {
                this.loaded = true;
                Bukkit.getScheduler().runTask(plugin, () -> plugin.getManager(BeeManager.class).patchBees());
            }
        });
        super.onEnable(plugin);
    }

    // It hides the bee itself, and by default the model of an invisible entity is invisible too
    @Override
    public boolean needsInvisibleBee() {
        return false;
    }

    // It saves the models with the bee: ours is remembered, so that it can be found when the type or its model changes
    @Override
    public void removeModel(Bee entity) {
        if (!this.loaded) {
            return;
        }
        PersistentDataContainer data = entity.getPersistentDataContainer();
        Keys.BEE_MODEL.get(data, PersistentDataType.STRING).ifPresent(model -> {
            BetterModel.registry(BukkitAdapter.adapt(entity)).ifPresent(registry -> registry.remove(model));
            Keys.BEE_MODEL.remove(data);
        });
    }

    // BetterModel changes the name of the file: redstone-bee is redstone_bee or redstone2dbee, depending on its version
    private static String id(String model) {
        return PackUtil.toPackName(model);
    }

    @Override
    protected boolean isLoaded() {
        return this.loaded;
    }

    @Override
    protected boolean exists(String model) {
        return BetterModel.modelOrNull(id(model)) != null;
    }

    @Override
    protected boolean show(Bee entity, String model, String animation, float scale) {
        PersistentDataContainer data = entity.getPersistentDataContainer();
        String id = id(model);
        EntityTracker tracker = BetterModel.modelOrNull(id).getOrCreate(BukkitAdapter.adapt(entity));
        Keys.BEE_MODEL.get(data, PersistentDataType.STRING)
                .filter(previous -> !previous.equals(id))
                .ifPresent(previous -> tracker.registry().remove(previous));
        Keys.BEE_MODEL.set(data, PersistentDataType.STRING, id);
        tracker.scaler(ModelScaler.defaultScaler().multiply(scale));
        return tracker.animate(animation, FLY);
    }

    @Override
    protected void scale(Bee entity, String model, float scale) {
        BetterModel.registry(BukkitAdapter.adapt(entity))
                .map(registry -> registry.tracker(id(model)))
                .ifPresent(tracker -> tracker.scaler(ModelScaler.defaultScaler().multiply(scale)));
    }
}
