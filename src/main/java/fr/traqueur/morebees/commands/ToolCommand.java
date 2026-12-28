package fr.traqueur.morebees.commands;

import fr.traqueur.commands.command.CommandContext;
import fr.traqueur.commands.command.CommandDefinition;
import fr.traqueur.commands.command.Parameter;
import fr.traqueur.morebees.api.Messages;
import fr.traqueur.morebees.api.models.Tool;
import fr.traqueur.morebees.api.util.Formatter;
import fr.traqueur.morebees.api.util.Util;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public class ToolCommand extends CommandDefinition<CommandSender> {

    private final Parameter<Player> player = this.required("player", Player.class);
    private final Parameter<Tool> tool = this.required("tool", Tool.class);

    public ToolCommand() {
        super("tool");

        this.permission("morebees.command.tool");
        this.description(Messages.TOOL_COMMAND_DESC.raw());
    }

    @Override
    protected void execute(CommandContext<CommandSender> context) {
        Player targetPlayer = context.get(this.player);
        Tool type = context.get(this.tool);

        Util.giveItem(targetPlayer, type.itemStack(List.of()));

        Messages.TOOL_COMMAND_SUCCESS.send(context.sender(), Formatter.all("player", targetPlayer.getName(), "tool", type.name()));
    }
}
