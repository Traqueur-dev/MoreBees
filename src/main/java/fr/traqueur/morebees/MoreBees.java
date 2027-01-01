package fr.traqueur.morebees;

import fr.traqueur.commands.CommandManager;
import fr.traqueur.commands.brigadier.Brigadier;
import fr.traqueur.commands.bukkit.BukkitCommands;
import fr.traqueur.ingenia.api.MachineType;
import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.hooks.Hook;
import fr.traqueur.morebees.api.hooks.ItemProviderHook;
import fr.traqueur.morebees.api.managers.BeeManager;
import fr.traqueur.morebees.api.managers.BeehiveManager;
import fr.traqueur.morebees.api.managers.ToolsManager;
import fr.traqueur.morebees.api.managers.UpgradesManager;
import fr.traqueur.morebees.api.models.BeeType;
import fr.traqueur.morebees.api.models.Upgrade;
import fr.traqueur.morebees.api.settings.BreedSettings;
import fr.traqueur.morebees.api.settings.CentrifugeSettings;
import fr.traqueur.morebees.api.settings.GlobalSettings;
import fr.traqueur.morebees.api.settings.Settings;
import fr.traqueur.morebees.api.settings.UpgradeSettings;
import fr.traqueur.morebees.api.util.Util;
import fr.traqueur.morebees.commands.MoreBeesRootCommand;
import fr.traqueur.morebees.commands.arguments.BeeTypeArgument;
import fr.traqueur.morebees.commands.arguments.MachineArgument;
import fr.traqueur.morebees.commands.arguments.UpgradeArgument;
import fr.traqueur.morebees.hooks.Hooks;
import fr.traqueur.morebees.listeners.CraftingListener;
import fr.traqueur.morebees.listeners.RecipeBookListener;
import fr.traqueur.morebees.managers.BeeManagerImpl;
import fr.traqueur.morebees.managers.BeehiveManagerImpl;
import fr.traqueur.morebees.managers.ToolsManagerImpl;
import fr.traqueur.morebees.managers.UpgradesManagerImpl;
import fr.traqueur.morebees.machines.BeeMachines;
import fr.traqueur.morebees.recipes.MoreBeesHook;
import fr.traqueur.morebees.serialization.*;
import fr.traqueur.morebees.settings.MessagesFile;
import fr.traqueur.morebees.settings.NameCheck;
import fr.traqueur.recipes.api.RecipeLoader;
import fr.traqueur.recipes.api.RecipesAPI;
import fr.traqueur.structura.api.Structura;
import fr.traqueur.structura.exceptions.StructuraException;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.core.config.Configurator;
import org.bstats.bukkit.Metrics;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public final class MoreBees extends BeePlugin {

    private static final int BSTATS_PLUGIN_ID = 28733;
    private static final long ITEMS_TIMEOUT = 600;

    private RecipesAPI recipesAPI;
    private RecipeLoader recipeLoader;
    private boolean filesLoaded;
    private BeeMachines machines;
    private RecipeBookListener recipeBook;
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

        this.machines = new BeeMachines(this);
        this.recipesAPI = new RecipesAPI(this, settings.debug());
        this.recipesAPI.registerHook(new MoreBeesHook(this, this.machines));
        // After RecipesAPI, which has to choose its recipe first
        this.registerListener(new CraftingListener(this, this.machines));
        this.recipeBook = new RecipeBookListener(this.getServer(), this.recipesAPI::recipes);
        this.registerListener(this.recipeBook);

        // The item plugins give their items to RecipesAPI and to the machines, so they must exist before them
        Hooks.initAll(this, this.machines);

        this.recipeLoader = this.recipesAPI.createLoader().addFolder("recipes");
        if (Hooks.areItemsLoaded()) {
            this.loadFiles();
        } else {
            // The hooks call reloadRecipes() once the items are there. If they never come, the console has to say what is missing
            Bukkit.getScheduler().runTaskLater(this, () -> {
                if (!this.filesLoaded) {
                    this.reloadRecipes();
                }
            }, ITEMS_TIMEOUT);
        }

        this.registerCommands();

        // One tick later every hook is there, but the item plugins may still be loading their items
        Bukkit.getScheduler().runTask(this, () -> {
            this.checkNames(Hook.getByClass(ItemProviderHook.class).isEmpty());
            // The recipes of the bees are there too, and players can already be online after a /reload
            this.recipeBook.unlockForOnlinePlayers();
        });

        this.getSLF4JLogger().info("MoreBees has been enabled in {}ms", (System.currentTimeMillis() - startTime));
    }

    @Override
    public void onDisable() {
        long startTime = System.currentTimeMillis();

        // Null when the startup failed before the commands
        if (this.commandManager != null) {
            this.commandManager.unregisterAll();
        }
        if (this.machines != null) {
            this.machines.close();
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
        this.loadFiles();
        this.getManager(BeeManager.class).registerRecipes();
        this.recipeBook.unlockForOnlinePlayers();
        // Called by the reload command, and by the item plugins once their items are loaded
        this.checkNames(true);
    }

    private void loadFiles() {
        this.filesLoaded = true;
        // Before the recipes, which give the machines
        this.machines.load();
        this.recipeLoader.load();
    }

    @Override
    public void saveDefaultConfig() {
        this.saveDefault("config.yml");
        this.saveDefault("messages.yml");
        this.saveDefault("breeds.yml");
        this.saveDefault("upgrades.yml");
        this.saveDefault("centrifuge.yml");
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
            CentrifugeSettings centrifuge = this.loadSettings("centrifuge.yml", CentrifugeSettings.class);
            Settings.register(BreedSettings.class, breeds);
            Settings.register(UpgradeSettings.class, upgrades);
            Settings.register(CentrifugeSettings.class, centrifuge);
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

    private void checkNames(boolean customItemsLoaded) {
        Predicate<String> isCustom = name -> {
            if (Material.getMaterial(name) != null) {
                return false;
            }
            // Too early to ask the item plugins: only a name written like a vanilla one can be wrong
            return customItemsLoaded ? this.isCustomItem(name) : !name.equals(name.toUpperCase(Locale.ROOT));
        };
        new NameCheck(this.materialNames(Material::isItem), this.materialNames(Material::isBlock), isCustom)
                .problems(this.getSettings(GlobalSettings.class), this.getSettings(BreedSettings.class))
                .forEach(problem -> this.getSLF4JLogger().warn("{}", problem));
    }

    private boolean isCustomItem(String name) {
        try {
            Util.getItemFromId(name);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private Set<String> materialNames(Predicate<Material> filter) {
        return Arrays.stream(Material.values())
                .filter(material -> !material.isLegacy() && filter.test(material))
                .map(Material::name)
                .collect(Collectors.toSet());
    }

    private void registerCommands() {
        this.commandManager = BukkitCommands.builder(this)
                .install(Brigadier.addon())
                .argumentType(BeeType.class, new BeeTypeArgument(this))
                .argumentType(Upgrade.class, new UpgradeArgument(this))
                .argumentType(MachineType.class, new MachineArgument(this.machines))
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
