package fr.traqueur.morebees.hooks.worldguard;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.protection.association.RegionAssociable;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.flags.registry.FlagRegistry;
import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.events.BeeMutateEvent;
import fr.traqueur.morebees.api.hooks.Hook;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/**
 * Adds the {@code bee-mutation} flag to the regions of WorldGuard.
 * It has to be created while the plugins load: WorldGuard takes no new flag once it is enabled.
 */
public class WorldGuardHook implements Hook {

    private static final String MUTATION_FLAG = "bee-mutation";

    private final StateFlag mutationFlag;

    public WorldGuardHook() {
        FlagRegistry registry = WorldGuard.getInstance().getFlagRegistry();
        if (registry.get(MUTATION_FLAG) instanceof StateFlag existing) {
            this.mutationFlag = existing;
        } else {
            this.mutationFlag = new StateFlag(MUTATION_FLAG, true);
            registry.register(this.mutationFlag);
        }
    }

    @Override
    public void onEnable(BeePlugin plugin) {
        plugin.registerListener(new MutationListener(this));
        plugin.getSLF4JLogger().info("WorldGuard hook enabled successfully!");
    }

    private boolean canMutate(Location location) {
        return WorldGuard.getInstance().getPlatform().getRegionContainer().createQuery()
                .testState(BukkitAdapter.adapt(location), (RegionAssociable) null, this.mutationFlag);
    }

    private record MutationListener(WorldGuardHook hook) implements Listener {

        @EventHandler(ignoreCancelled = true)
        public void onMutate(BeeMutateEvent event) {
            if (!this.hook.canMutate(event.getBlock().getLocation())) {
                event.setCancelled(true);
            }
        }
    }
}
