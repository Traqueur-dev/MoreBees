package fr.traqueur.morebees.commands;

import fr.traqueur.commands.command.CommandContext;
import fr.traqueur.commands.command.CommandDefinition;
import fr.traqueur.commands.description.CommandDescription;
import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.Messages;
import fr.traqueur.morebees.api.util.MiniMessageHelper;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.CommandSender;

public class MoreBeesRootCommand extends CommandDefinition<CommandSender> {

    private final BeePlugin plugin;

    public MoreBeesRootCommand(BeePlugin plugin) {
        super("morebees");
        this.plugin = plugin;

        this.aliases("bees", "mb", "bee");
        // Also checked for the subcommands: plugin.yml gives it with each of their permissions
        this.permission("morebees.command.help");
        this.subcommand(new EggCommand());
        this.subcommand(new HoneyCommand());
        this.subcommand(new MachineCommand());
        this.subcommand(new ReloadCommand(plugin));
        this.subcommand(new SpawnCommand(plugin));
        this.subcommand(new ToolCommand());
        this.subcommand(new UpgradeCommand());
    }

    @Override
    protected void execute(CommandContext<CommandSender> context) {
        CommandSender sender = context.sender();
        StringBuilder message = new StringBuilder();
        message.append(Messages.COMMAND_HELP_TITLE.raw()
                .replace("%plugin%", this.plugin.getPluginMeta().getName())
                .replace("%authors%", String.join(", ", this.plugin.getPluginMeta().getAuthors()))
                .replace("%version%", this.plugin.getPluginMeta().getVersion())
        );
        for (CommandDescription subcommand : CommandDescription.of(context.command()).children()) {
            if (subcommand.permission().map(sender::hasPermission).orElse(true)) {
                message.append("\n").append(Messages.COMMAND_SYNTAX.raw()
                        .replace("%usage%", MiniMessage.miniMessage().escapeTags(subcommand.usage()))
                        .replace("%description%", subcommand.description()));
            }
        }
        sender.sendMessage(MiniMessageHelper.parse(message.toString()));
    }
}
