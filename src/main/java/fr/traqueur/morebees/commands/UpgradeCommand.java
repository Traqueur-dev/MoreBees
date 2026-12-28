package fr.traqueur.morebees.commands;

import fr.traqueur.commands.command.CommandContext;
import fr.traqueur.commands.command.CommandDefinition;
import fr.traqueur.commands.command.Parameter;
import fr.traqueur.morebees.api.Messages;
import fr.traqueur.morebees.api.models.Upgrade;
import fr.traqueur.morebees.api.util.Formatter;
import fr.traqueur.morebees.api.util.Util;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class UpgradeCommand extends CommandDefinition<CommandSender> {

    private final Parameter<Player> player = this.required("player", Player.class);
    private final Parameter<Upgrade> upgrade = this.required("upgrade", Upgrade.class);

    public UpgradeCommand() {
        super("upgrade");

        this.permission("morebees.command.upgrade");
        this.description(Messages.UPGRADE_COMMAND_DESC.raw());
    }

    @Override
    protected void execute(CommandContext<CommandSender> context) {
        Player targetPlayer = context.get(this.player);
        Upgrade toGive = context.get(this.upgrade);

        Util.giveItem(targetPlayer, toGive.build());

        Messages.UPGRADE_COMMAND_SUCCESS.send(context.sender(), Formatter.all("player", targetPlayer.getName(), "upgrade", toGive.id()));
    }
}
