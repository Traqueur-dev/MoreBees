package fr.traqueur.morebees.commands.arguments;

import fr.traqueur.commands.argument.ArgumentType;
import fr.traqueur.commands.argument.ParseResult;
import fr.traqueur.commands.message.MessageKeys;
import fr.traqueur.commands.suggestion.Suggestion;
import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.models.BeeType;
import fr.traqueur.morebees.api.settings.GlobalSettings;
import org.bukkit.command.CommandSender;

import java.util.List;

public class BeeTypeArgument implements ArgumentType<CommandSender, BeeType> {

    private final BeePlugin plugin;

    public BeeTypeArgument(BeePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public Class<BeeType> valueType() {
        return BeeType.class;
    }

    @Override
    public ParseResult<BeeType> parse(CommandSender sender, String input) {
        return this.plugin.getSettings(GlobalSettings.class).getBeeType(input)
                .map(ParseResult::success)
                .orElseGet(() -> ParseResult.failure(MessageKeys.ARGUMENT_CHOICE_INVALID
                        .with("input", input)
                        .with("choices", String.join(", ", this.ids()))));
    }

    @Override
    public List<Suggestion> suggest(CommandSender sender, String input) {
        return this.ids().stream().map(Suggestion::of).toList();
    }

    // Read each time: the settings change on reload
    private List<String> ids() {
        return this.plugin.getSettings(GlobalSettings.class).bees().stream().map(BeeType::type).toList();
    }
}
