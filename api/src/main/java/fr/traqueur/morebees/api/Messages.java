package fr.traqueur.morebees.api;

import fr.traqueur.morebees.api.util.Formatter;
import fr.traqueur.morebees.api.util.MiniMessageHelper;
import fr.traqueur.structura.api.Loadable;
import org.bukkit.command.CommandSender;

/**
 * Enum representing various messages used in the MoreBees plugin.
 * Each message can be formatted and sent to a CommandSender.
 */
public enum Messages implements Loadable {

    /** First line of the help. */
    COMMAND_HELP_TITLE("<green>%plugin% %version% <gray>by <gold>%authors%<gray> - Commands List"),
    /** A command in the help. */
    COMMAND_SYNTAX("<white>%usage% <gray>► <gold>%description%"),

    /** Description of the reload command. */
    RELOAD_COMMAND_DESC("<gray>Reloads the plugin configuration."),
    /** After a reload. */
    RELOAD_SUCCESS("<green>Configuration reloaded successfully!"),

    /** When the amount is too high for one stack. */
    COMMAND_AMOUNT_INVALID("<red>Invalid amount for %amount%! Please choose a number between 1 and %max-amount%."),

    /** Description of the egg command. */
    EGG_COMMAND_DESC("<gray>Gives you a bee egg."),
    /** After the egg command. */
    EGG_COMMAND_SUCCESS("<green>Successfully given %amount% %beetype% egg(s) to %player%!"),

    /** Description of the spawn command. */
    SPAWN_COMMAND_DESC("<gray>Spawn a bee at the player location."),
    /** After the spawn command. */
    SPAWN_COMMAND_SUCCESS("<green>Successfully spawned a %beetype% bee at your location!"),

    /** Description of the honey command. */
    HONEY_COMMAND_DESC("<gray>Gives you honey from a bee type."),
    /** After the honey command. */
    HONEY_COMMAND_SUCCESS("<green>Successfully given %amount% honey from %beetype% to %player%!"),

    /** Description of the machine command. */
    MACHINE_COMMAND_DESC("<gray>Gives a machine to a player."),
    /** After the machine command. */
    MACHINE_COMMAND_SUCCESS("<green>Successfully given %machine% to %player%!"),

    /** Content of a jar without a bee. */
    EMPTY_BEE_JAR("<red>Empty"),
    /** Content of a box without a bee. */
    EMPTY_BEE_BOX("<red>Empty"),
    /** The bee of a jar. */
    BEE_JAR_CONTENT("%beetype%"),
    /** Each bee type of a box. */
    BEE_BOX_CONTENT("%beetype% x%amount%"),

    /** When a player clicks a bee with a full tool. */
    TOOL_FULL("<red>Your %tool% is already full!"),

    /** Description of the tool command. */
    TOOL_COMMAND_DESC("<gray>Gives a tool to a player."),
    /** After the tool command. */
    TOOL_COMMAND_SUCCESS("<green>Successfully given %tool% to %player%!"),

    /** An upgrade that gives honeycombs. */
    PRODUCE_BLOCKS_NO("<red>No"),
    /** An upgrade that gives honey blocks. */
    PRODUCE_BLOCKS_YES("<green>Yes"),

    /** Description of the upgrade command. */
    UPGRADE_COMMAND_DESC("<gray>Gives an upgrade to a player."),
    /** After the upgrade command. */
    UPGRADE_COMMAND_SUCCESS("<green>Successfully given %upgrade% to %player%!"),;

    /** The raw message string for this enum constant. */
    private final String message;

    /**
     * Constructs a Messages enum with the specified message.
     *
     * @param message The raw message string.
     */
    Messages(String message) {
        this.message = message;
    }

    /**
     * Returns the raw message string for this enum constant.
     *
     * @return The raw message string.
     */
    public String raw() {
        return this.message;
    }

    /**
     * Sends the formatted message to the specified CommandSender.
     *
     * @param sender The CommandSender to send the message to.
     * @param formatters Optional formatters to apply to the message.
     */
    public void send(CommandSender sender, Formatter... formatters) {
       String formattedMessage = this.message;
        for (Formatter formatter : formatters) {
            formattedMessage = formatter.handle(BeePlugin.getPlugin(BeePlugin.class), formattedMessage);
        }
        sender.sendMessage(MiniMessageHelper.parse(formattedMessage));
    }

}
