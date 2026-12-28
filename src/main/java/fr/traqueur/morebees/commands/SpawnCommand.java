package fr.traqueur.morebees.commands;

import fr.traqueur.commands.api.arguments.Arguments;
import fr.traqueur.commands.spigot.Command;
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
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

public class SpawnCommand extends Command<@NotNull BeePlugin> {

    public SpawnCommand(BeePlugin plugin) {
        super(plugin, "spawn");

        this.setPermission("morebees.command.spawn");
        this.setDescription(Messages.SPAWN_COMMAND_DESC.raw());

        this.addArgs("beetype", BeeType.class);
        this.addOptionalArgs("baby", Boolean.class);
        this.addOptionalArgs("nectar", Boolean.class);
        this.setGameOnly(true);
    }

    @Override
    public void execute(CommandSender sender, Arguments arguments) {
        BeeType beeType = arguments.get("beetype");
        Player player = (Player) sender;
        Optional<Boolean> babyOptional = arguments.getOptional("baby");
        Optional<Boolean> nectarOptional = arguments.getOptional("nectar");
        boolean nectar = nectarOptional.orElse(false);
        boolean baby = babyOptional.orElse(false);

        BeeManager beeManager = getPlugin().getManager(BeeManager.class);

        if (!beeManager.spawnBee(player.getLocation(), beeType, CreatureSpawnEvent.SpawnReason.COMMAND, baby, nectar)) {
            // Same text as the vanilla /summon command, translated by the client
            sender.sendMessage(Component.translatable("commands.summon.failed", NamedTextColor.RED));
            return;
        }
        Messages.SPAWN_COMMAND_SUCCESS.send(sender, Formatter.format("beetype", beeType.displayName()));
    }
}
