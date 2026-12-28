package fr.traqueur.morebees.commands;

import fr.traqueur.commands.command.CommandContext;
import fr.traqueur.commands.command.CommandDefinition;
import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.Messages;
import fr.traqueur.morebees.api.managers.BeeManager;
import fr.traqueur.morebees.api.managers.UpgradesManager;
import org.bukkit.command.CommandSender;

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
        this.plugin.reloadConfig();

        this.plugin.reloadRecipes();
        // What is already loaded follows the new settings too
        this.plugin.getManager(BeeManager.class).patchBees();
        this.plugin.getManager(UpgradesManager.class).loadBeehives();
        Messages.RELOAD_SUCCESS.send(context.sender());
    }
}
