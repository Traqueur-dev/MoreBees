package fr.traqueur.morebees.commands;

import fr.traqueur.commands.command.CommandContext;
import fr.traqueur.commands.command.CommandDefinition;
import fr.traqueur.commands.command.Parameter;
import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.Messages;
import fr.traqueur.morebees.api.managers.BeeManager;
import fr.traqueur.morebees.api.models.BeeType;
import fr.traqueur.morebees.api.util.Formatter;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.CreatureSpawnEvent;

public class SpawnCommand extends CommandDefinition<CommandSender> {

    private final BeePlugin plugin;
    private final Parameter<BeeType> beeType = this.required("beetype", BeeType.class);
    private final Parameter<Boolean> baby = this.optional("baby", Boolean.class, false);
    private final Parameter<Boolean> nectar = this.optional("nectar", Boolean.class, false);

    public SpawnCommand(BeePlugin plugin) {
        super("spawn");
        this.plugin = plugin;

        this.permission("morebees.command.spawn");
        this.description(Messages.SPAWN_COMMAND_DESC.raw());
        this.senderType(Player.class);
    }

    @Override
    protected void execute(CommandContext<CommandSender> context) {
        Player player = (Player) context.sender();
        BeeType type = context.get(this.beeType);

        BeeManager beeManager = this.plugin.getManager(BeeManager.class);

        if (!beeManager.spawnBee(player.getLocation(), type, CreatureSpawnEvent.SpawnReason.COMMAND, context.get(this.baby), context.get(this.nectar))) {
            // Same text as the vanilla /summon command, translated by the client
            player.sendMessage(Component.translatable("commands.summon.failed", NamedTextColor.RED));
            return;
        }
        Messages.SPAWN_COMMAND_SUCCESS.send(player, Formatter.format("beetype", type.displayName()));
    }
}
