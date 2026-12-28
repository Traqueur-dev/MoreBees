package fr.traqueur.morebees;

import fr.traqueur.commands.CommandManager;
import fr.traqueur.commands.brigadier.Brigadier;
import fr.traqueur.commands.bukkit.BukkitCommands;
import fr.traqueur.morebees.api.BeePlugin;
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
import fr.traqueur.morebees.settings.MessagesFile;
import fr.traqueur.recipes.api.RecipeLoader;
import fr.traqueur.recipes.api.RecipesAPI;
import fr.traqueur.structura.api.Structura;
import fr.traqueur.structura.exceptions.StructuraException;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.core.config.Configurator;
import org.bstats.bukkit.Metrics;
import org.bukkit.command.CommandSender;

import java.util.List;

public final class MoreBees extends BeePlugin {

    private static final int BSTATS_PLUGIN_ID = 28733;

    private RecipesAPI recipesAPI;
    private RecipeLoader recipeLoader;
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

        this.recipesAPI = new RecipesAPI(this, settings.debug());
        this.recipesAPI.registerHook(new MoreBeesHook(this));

        // The item plugins give their items to RecipesAPI, so it must exist before them
        Hooks.initAll(this);

        this.recipeLoader = this.recipesAPI.createLoader().addFolder("recipes");
        this.recipeLoader.load();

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
        this.recipesAPI.unregisterAll();
        this.recipeLoader.load();
        this.getManager(BeeManager.class).registerRecipes();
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
        this.loadMessages();
    }

    private void loadMessages() {
        MessagesFile file = new MessagesFile(this.getDataPath().resolve("messages.yml"));
        try {
            file.load();
            List<String> missing = file.missingKeys();
            if (!missing.isEmpty()) {
                this.getSLF4JLogger().warn("Missing in messages.yml, the default text is used: {}", String.join(", ", missing));
            }
        } catch (StructuraException e) {
            this.getSLF4JLogger().error("Some messages could not be loaded. {}", e.getMessage());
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
            // Structura already names the file and the line, except when it could not read the file at all
            String reason = e instanceof StructuraException error && error.source().isPresent()
                    ? error.getMessage()
                    : path + ": " + e.getMessage();
            throw new IllegalStateException("Could not load " + reason, e);
        }
    }

    private void saveDefault(String path) {
        if (!this.getDataPath().resolve(path).toFile().exists()) {
            this.saveResource(path, false);
        }
    }
}
