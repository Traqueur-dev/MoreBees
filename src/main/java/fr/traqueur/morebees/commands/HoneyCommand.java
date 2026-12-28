package fr.traqueur.morebees.commands;

import fr.traqueur.commands.argument.ArgumentTypes;
import fr.traqueur.commands.command.CommandContext;
import fr.traqueur.commands.command.CommandDefinition;
import fr.traqueur.commands.command.Parameter;
import fr.traqueur.commands.suggestion.SuggestionProvider;
import fr.traqueur.morebees.api.Messages;
import fr.traqueur.morebees.api.models.BeeType;
import fr.traqueur.morebees.api.util.Formatter;
import fr.traqueur.morebees.api.util.Util;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class HoneyCommand extends CommandDefinition<CommandSender> {

    private final Parameter<Player> player = this.required("player", Player.class);
    private final Parameter<BeeType> beeType = this.required("beetype", BeeType.class);
    private final Parameter<Boolean> block = this.required("block", Boolean.class);
    private final Parameter<Integer> amount = this.optional("amount", ArgumentTypes.integer(1, 64), 1);

    public HoneyCommand() {
        super("honey");

        this.permission("morebees.command.honey");
        this.description(Messages.HONEY_COMMAND_DESC.raw());
        this.suggests(this.amount, SuggestionProvider.of("1", "8", "16", "32", "64"));
    }

    @Override
    protected void execute(CommandContext<CommandSender> context) {
        Player targetPlayer = context.get(this.player);
        BeeType type = context.get(this.beeType);
        int count = context.get(this.amount);

        ItemStack honey = type.honey(1, context.get(this.block));
        if(count > honey.getMaxStackSize()) {
            Messages.COMMAND_AMOUNT_INVALID.send(context.sender(), Formatter.all("amount", count, "max-amount", honey.getMaxStackSize()));
            return;
        }

        honey.setAmount(count);
        Util.giveItem(targetPlayer, honey);
        Messages.HONEY_COMMAND_SUCCESS.send(context.sender(), Formatter.all("player", targetPlayer.getName(), "amount", count, "beetype", type.displayName()));
    }
}
