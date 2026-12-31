package fr.traqueur.morebees.hooks.models;

import com.ticxo.modelengine.api.ModelEngineAPI;
import com.ticxo.modelengine.api.model.ActiveModel;
import com.ticxo.modelengine.api.model.ModeledEntity;
import fr.traqueur.morebees.api.serialization.Keys;
import org.bukkit.entity.Bee;
import org.bukkit.persistence.PersistentDataType;

public class ModelEngineHook extends ModelHook {

    public ModelEngineHook() {
        super("ModelEngine");
    }

    @Override
    public boolean needsInvisibleBee() {
        return true;
    }

    @Override
    public void removeModel(Bee entity) {
        if (Keys.BEE_HIDDEN_BY_MODEL.get(entity.getPersistentDataContainer(), PersistentDataType.BOOLEAN).isPresent()) {
            ModelEngineAPI.removeModeledEntity(entity);
        }
    }

    @Override
    protected boolean exists(String model) {
        return ModelEngineAPI.getAPI().getModelRegistry().get(model) != null;
    }

    @Override
    protected boolean show(Bee entity, String model, String animation, float scale) {
        ModeledEntity modeledEntity = ModelEngineAPI.createModeledEntity(entity);
        ActiveModel activeModel = ModelEngineAPI.createActiveModel(model);
        boolean played = activeModel.getAnimationHandler().playAnimation(animation, 0.3, 0.3, 1, true) != null;
        if (scale != 1f) {
            activeModel.setScale(scale);
        }
        modeledEntity.addModel(activeModel, true);
        return played;
    }

    @Override
    protected void scale(Bee entity, String model, float scale) {
        ModeledEntity modeledEntity = ModelEngineAPI.getModeledEntity(entity);
        if (modeledEntity != null) {
            modeledEntity.getModel(model).ifPresent(activeModel -> activeModel.setScale(scale));
        }
    }
}
