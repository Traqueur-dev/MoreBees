package fr.traqueur.morebees;

import fr.traqueur.commands.CommandManager;
import fr.traqueur.commands.brigadier.Brigadier;
import fr.traqueur.commands.bukkit.BukkitCommands;
import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.Messages;
import fr.traqueur.morebees.api.managers.BeeManager;
import fr.traqueur.morebees.api.managers.BeehiveManager;
import fr.traqueur.morebees.api.managers.ToolsManager;
import fr.traqueur.morebees.api.managers.UpgradesManager;
import fr.traqueur.morebees.api.models.BeeType;
import fr.traqueur.morebees.api.models.Upgrade;
import fr.traqueur.morebees.api.settings.BreedSettings;
import fr.traqueur.morebees.api.settings.GlobalSettings;
import fr.traqueur.morebees.api.settings.Settings;
import fr.traqueur.morebees.api.settings.UpgradeSettings;
import fr.traqueur.morebees.commands.MoreBeesRootCommand;
import fr.traqueur.morebees.commands.arguments.BeeTypeArgument;
import fr.traqueur.morebees.commands.arguments.UpgradeArgument;
import fr.traqueur.morebees.hooks.Hooks;
import fr.traqueur.morebees.managers.BeeManagerImpl;
import fr.traqueur.morebees.managers.BeehiveManagerImpl;
import fr.traqueur.morebees.managers.ToolsManagerImpl;
import fr.traqueur.morebees.managers.UpgradesManagerImpl;
import fr.traqueur.morebees.recipes.MoreBeesHook;
import fr.traqueur.morebees.serialization.*;
import fr.traqueur.recipes.api.RecipeLoader;
import fr.traqueur.recipes.api.RecipesAPI;
import fr.traqueur.recipes.api.hook.Hook;
import fr.traqueur.structura.api.Structura;
import fr.traqueur.structura.exceptions.StructuraException;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.core.config.Configurator;
import org.bstats.bukkit.Metrics;
import org.bukkit.command.CommandSender;

public final class MoreBees extends BeePlugin {

    private static final int BSTATS_PLUGIN_ID = 28733;

    private RecipesAPI recipesAPI;
    private RecipeLoader recipeLoader;
    private MoreBeesHook recipesHook;
    private CommandManager<CommandSender> commandManager;

    @Override
    public void onLoad() {
        // WorldGuard only takes new flags before it is enabled
        Hooks.WORLD_GUARD.load(this);
    }

    @Override
    public void onEnable() {
        long startTime = System.currentTimeMillis();

        new Metrics(this, BSTATS_PLUGIN_ID);

        this.saveDefaultConfig();
        this.reloadConfig();

        GlobalSettings settings = this.getSettings(GlobalSettings.class);

        UpgradeDataTypeImpl.init(this);
        BeeTypeDataTypeImpl.init(this);
        BeehiveDataTypeImpl.init();
        ToolDataTypeImpl.init();
        BeeDataDataTypeImpl.init();

        this.registerManager(BeeManager.class, new BeeManagerImpl());
        this.registerManager(UpgradesManager.class, new UpgradesManagerImpl());
        this.registerManager(BeehiveManager.class, new BeehiveManagerImpl());
        this.registerManager(ToolsManager.class, new ToolsManagerImpl());

        Hooks.initAll(this);

        // RecipesAPI must be created on the first tick, once the recipe registries are ready.
        this.recipesHook = new MoreBeesHook(this);
        Hook.addHook(this.recipesHook);
        this.recipesAPI = new RecipesAPI(this, settings.debug());
        this.recipeLoader = this.recipesAPI.createLoader().addFolder("recipes");
        this.loadRecipeFiles();

        this.registerCommands();

        this.getSLF4JLogger().info("MoreBees has been enabled in {}ms", (System.currentTimeMillis() - startTime));
    }

    @Override
    public void onDisable() {
        long startTime = System.currentTimeMillis();

        // Null when the startup failed before the commands
        if (this.commandManager != null) {
            this.commandManager.unregisterAll();
        }

        this.getSLF4JLogger().info("MoreBees has been disabled in {}ms", (System.currentTimeMillis() - startTime));
    }

    @Override
    public CommandManager<CommandSender> getCommandManager() {
        return commandManager;
    }

    @Override
    public RecipesAPI getRecipesAPI() {
        return recipesAPI;
    }

    @Override
    public RecipeLoader getRecipeLoader() {
        return recipeLoader;
    }

    @Override
    public void reloadRecipes() {
        this.recipesAPI.unregisterRecipes();
        this.loadRecipeFiles();
        this.getManager(BeeManager.class).registerRecipes();
    }

    private void loadRecipeFiles() {
        try {
            this.recipeLoader.load();
        } catch (RuntimeException e) {
            this.getSLF4JLogger().error("Some recipe files could not be registered: {}", e.getMessage());
        }
        this.recipesHook.removeBrokenRecipes(this.recipesAPI);
    }

    @Override
    public void saveDefaultConfig() {
        this.saveDefault("config.yml");
        this.saveDefault("messages.yml");
        this.saveDefault("breeds.yml");
        this.saveDefault("upgrades.yml");
    }

    @Override
    public void reloadConfig() {
        GlobalSettings previous = Settings.get(GlobalSettings.class);
        GlobalSettings settings = this.loadSettings("config.yml", GlobalSettings.class);
        // Breeds and mutations check their bee types against the registered settings while they are read
        Settings.register(GlobalSettings.class, settings);
        try {
            BreedSettings breeds = this.loadSettings("breeds.yml", BreedSettings.class);
            UpgradeSettings upgrades = this.loadSettings("upgrades.yml", UpgradeSettings.class);
            Settings.register(BreedSettings.class, breeds);
            Settings.register(UpgradeSettings.class, upgrades);
        } catch (IllegalStateException e) {
            // At startup there is nothing to go back to, and the plugin stops
            if (previous != null) {
                Settings.register(GlobalSettings.class, previous);
            }
            throw e;
        }
        // The console only shows INFO and above, debug messages go to logs/latest.log
        Configurator.setLevel(this.getSLF4JLogger().getName(), settings.debug() ? Level.DEBUG : Level.INFO);
        try {
            Structura.loadEnum(this.getDataPath().resolve("messages.yml"), Messages.class);
        } catch (StructuraException e) {
            this.getSLF4JLogger().error("Failed to load messages.yml, some messages will be by default", e);
        }
    }

    private void registerCommands() {
        this.commandManager = BukkitCommands.builder(this)
                .install(Brigadier.addon())
                .argumentType(BeeType.class, new BeeTypeArgument(this))
                .argumentType(Upgrade.class, new UpgradeArgument(this))
                .build();
        this.commandManager.register(new MoreBeesRootCommand(this));
    }

    private <T extends Settings> T loadSettings(String path, Class<T> clazz) {
        try {
            return Structura.load(this.getDataPath().resolve(path), clazz);
        } catch (RuntimeException e) {
            // The reason is in the deepest cause, the others only name the class being read
            Throwable reason = e;
            while (reason.getCause() != null) {
                reason = reason.getCause();
            }
            throw new IllegalStateException("Could not load " + path + ": " + reason.getMessage(), e);
        }
    }

    private void saveDefault(String path) {
        if (!this.getDataPath().resolve(path).toFile().exists()) {
            this.saveResource(path, false);
        }
    }
}
