package fr.traqueur.morebees.hooks.jobs;

import com.gamingmesh.jobs.container.ActionInfo;
import com.gamingmesh.jobs.container.ActionType;
import fr.traqueur.morebees.api.models.BeeType;

public record MoreBeesActionInfo(BeeType beeType) implements ActionInfo {

    @Override
    public String getName() {
        System.out.println("[DEBUG] the name is " + this.beeType.type()+"_honeycomb");
        return this.beeType.type()+"_honeycomb";
    }

    @Override
    public String getNameWithSub() {
        return getName();
    }

    @Override
    public ActionType getType() {
        return ActionType.COLLECT;
    }
}
