package fr.traqueur.morebees.commands;

import fr.traqueur.commands.command.CommandContext;
import fr.traqueur.commands.command.CommandDefinition;
import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.Messages;
import fr.traqueur.morebees.api.managers.BeeManager;
import fr.traqueur.morebees.api.managers.UpgradesManager;
import fr.traqueur.structura.exceptions.StructuraException;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;
import org.yaml.snakeyaml.error.YAMLException;

public class ReloadCommand extends CommandDefinition<CommandSender> {

    private final BeePlugin plugin;

    public ReloadCommand(BeePlugin plugin) {
        super("reload");
        this.plugin = plugin;

        this.permission("morebees.command.reload");
        this.description(Messages.RELOAD_COMMAND_DESC.raw());
    }

    @Override
    protected void execute(CommandContext<CommandSender> context) {
        try {
            this.plugin.reloadConfig();
        } catch (IllegalStateException e) {
            this.report(context.sender(), e);
            return;
        }

        this.plugin.reloadRecipes();
        // What is already loaded follows the new settings too
        this.plugin.getManager(BeeManager.class).patchBees();
        this.plugin.getManager(UpgradesManager.class).loadBeehives();
        Messages.RELOAD_SUCCESS.send(context.sender());
    }

    private void report(CommandSender sender, IllegalStateException error) {
        Throwable reason = error;
        while (reason.getCause() != null) {
            reason = reason.getCause();
        }
        // A mistake in a file is explained by its message, anything else needs the stack trace
        if (reason instanceof YAMLException || reason instanceof StructuraException || reason instanceof IllegalArgumentException) {
            this.plugin.getSLF4JLogger().error("Nothing was reloaded. {}", error.getMessage());
        } else {
            this.plugin.getSLF4JLogger().error("Nothing was reloaded. {}", error.getMessage(), error);
        }
        // Not MiniMessage: the reason can quote tags from the file
        sender.sendMessage(Component.text(error.getMessage(), NamedTextColor.RED));
    }
}
