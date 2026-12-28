package fr.traqueur.morebees.hooks.modelengine;

import org.bukkit.entity.Bee;

import java.util.HashSet;
import java.util.Set;

public class BeeGrowWatcher implements Runnable {

    private final ModelEngineHook hook;
    private final Set<Bee> trackedBees;

    public BeeGrowWatcher(ModelEngineHook hook) {
        this.hook = hook;
        this.trackedBees = new HashSet<>();
    }

    public void track(Bee bee) {
        this.trackedBees.add(bee);
    }

    @Override
    public void run() {
        // A bee that is unloaded is tracked again when it comes back
        this.trackedBees.removeIf(bee -> !bee.isValid());
        this.trackedBees.removeIf(bee -> {
            if (!bee.isAdult()) {
                return false;
            }
            this.hook.grow(bee);
            return true;
        });
    }
}
