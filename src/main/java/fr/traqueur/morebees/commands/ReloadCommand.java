package fr.traqueur.morebees.commands;

import fr.traqueur.commands.api.arguments.Arguments;
import fr.traqueur.commands.spigot.Command;
import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.Messages;
import fr.traqueur.morebees.recipes.RecipeFiles;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

public class ReloadCommand extends Command<@NotNull BeePlugin> {

    public ReloadCommand(BeePlugin plugin) {
        super(plugin, "reload");

        this.setPermission("morebees.command.reload");
        this.setDescription(Messages.RELOAD_COMMAND_DESC.raw());
    }

    @Override
    public void execute(CommandSender sender, Arguments arguments) {
        this.getPlugin().reloadConfig();

        RecipeFiles.reload(this.getPlugin());
        Messages.RELOAD_SUCCESS.send(sender);
    }
}
