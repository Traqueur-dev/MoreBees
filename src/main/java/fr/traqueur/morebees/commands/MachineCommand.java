package fr.traqueur.morebees.commands;

import fr.traqueur.commands.command.CommandContext;
import fr.traqueur.commands.command.CommandDefinition;
import fr.traqueur.commands.command.Parameter;
import fr.traqueur.morebees.api.Messages;
import fr.traqueur.ingenia.api.MachineType;
import fr.traqueur.morebees.api.util.Formatter;
import fr.traqueur.morebees.api.util.Util;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class MachineCommand extends CommandDefinition<CommandSender> {

    private final Parameter<Player> player = this.required("player", Player.class);
    private final Parameter<MachineType> machine = this.required("machine", MachineType.class);

    public MachineCommand() {
        super("machine");

        this.permission("morebees.command.machine");
        this.description(Messages.MACHINE_COMMAND_DESC.raw());
    }

    @Override
    protected void execute(CommandContext<CommandSender> context) {
        Player targetPlayer = context.get(this.player);
        MachineType toGive = context.get(this.machine);

        Util.giveItem(targetPlayer, toGive.item());

        Messages.MACHINE_COMMAND_SUCCESS.send(context.sender(), Formatter.all("player", targetPlayer.getName(), "machine", toGive.key().getKey()));
    }
}
