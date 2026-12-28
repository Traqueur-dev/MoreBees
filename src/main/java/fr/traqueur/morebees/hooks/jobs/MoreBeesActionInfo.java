package fr.traqueur.morebees.hooks.jobs;

import com.gamingmesh.jobs.container.ActionInfo;
import com.gamingmesh.jobs.container.ActionType;
import fr.traqueur.morebees.api.models.BeeType;

public record MoreBeesActionInfo(BeeType beeType) implements ActionInfo {

    @Override
    public String getName() {
        return this.beeType.type()+"_honeycomb";
    }

    @Override
    public String getNameWithSub() {
        // Jobs reads the job entry "redstone-bee_honeycomb" as "REDSTONE:bee_honeycomb"
        return getName().replaceFirst("-", ":");
    }

    @Override
    public ActionType getType() {
        return ActionType.COLLECT;
    }
}
