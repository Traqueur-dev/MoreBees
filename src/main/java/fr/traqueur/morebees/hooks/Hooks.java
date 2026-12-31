package fr.traqueur.morebees.hooks;

import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.hooks.Hook;
import fr.traqueur.morebees.api.hooks.ItemProviderHook;
import fr.traqueur.morebees.hooks.jobs.JobsHook;
import fr.traqueur.morebees.hooks.modelengine.ModelEngineHook;
import fr.traqueur.morebees.hooks.worldguard.WorldGuardHook;
import fr.traqueur.morebees.machines.BeeMachines;
import fr.traqueur.morebees.recipes.ItemProviderRecipeHook;
import org.bukkit.Bukkit;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

public enum Hooks {

    MODEL_ENGINE("ModelEngine", () -> new ModelEngineHook()),
    ITEMS_ADDER("ItemsAdder", () -> new ItemsAdderHook()),
    ORAXEN("Oraxen", () -> new OraxenHook()),
    NEXO("Nexo", () -> new NexoHook()),
    CRAFT_ENGINE("CraftEngine", () -> new CraftEngineHook()),
    JOBS("Jobs", () -> new JobsHook()),
    WORLD_GUARD("WorldGuard", () -> new WorldGuardHook())
    ;

    private final String pluginName;
    private final Supplier<? extends Hook> hookSupplier;
    private Hook hook;
    private boolean enabled;

    private static final Set<Hooks> TO_RETRY = new HashSet<>();

    Hooks(String pluginName, Supplier<? extends Hook> hookSupplier) {
        this.pluginName = pluginName;
        this.hookSupplier = hookSupplier;
    }


    public <T extends Hook> Optional<T> get() {
        //noinspection unchecked
        return Optional.ofNullable((T) hook);
    }

    /**
     * Creates the hook while the plugins load, for what has to be done before its plugin is enabled.
     */
    public void load(BeePlugin plugin) {
        if (Bukkit.getPluginManager().getPlugin(pluginName) == null) {
            return;
        }
        try {
            hook = hookSupplier.get();
        } catch (Exception | LinkageError e) {
            plugin.getSLF4JLogger().error("Could not load the {} hook, check the version of this plugin: {}", pluginName, e.toString());
        }
    }

    private boolean init(BeePlugin plugin, BeeMachines machines) {
        if (enabled || Bukkit.getPluginManager().getPlugin(pluginName) == null) {
            return false;
        }
        try {
            if (hook == null) {
                hook = hookSupplier.get();
            }
            Hook.register(hook);
            if (hook instanceof ItemProviderHook provider) {
                plugin.getRecipesAPI().registerHook(new ItemProviderRecipeHook(pluginName, provider));
                machines.registerHook(pluginName, provider);
            }
            enabled = true;
        } catch (Exception | LinkageError e) {
            // A LinkageError means an incompatible version of the plugin: only this hook is lost.
            Hook.HOOKS.remove(hook);
            hook = null;
            plugin.getSLF4JLogger().error("Could not enable the {} hook, check the version of this plugin: {}", pluginName, e.toString());
        }
        return true;
    }

    /**
     * Tells whether the files can be read: before that, the items of the other plugins would look like mistakes.
     */
    public static boolean areItemsLoaded() {
        return Hook.getByClass(ItemProviderHook.class).stream()
                .allMatch(hook -> !(hook instanceof LateItems late) || late.areItemsLoaded());
    }

    public static void initAll(BeePlugin plugin, BeeMachines machines) {
        for (Hooks hooks : Hooks.values()) {
            if (!hooks.init(plugin, machines)) {
                TO_RETRY.add(hooks);
            }
        }
        Bukkit.getScheduler().runTask(plugin, () -> {
            for (Hooks hooks : TO_RETRY) {
                if (!hooks.init(plugin, machines)) {
                    plugin.getSLF4JLogger().debug("{} hook failed to initialize...", hooks.pluginName);
                }
            }
            TO_RETRY.clear();
        });
    }
}
