package fr.traqueur.morebees.commands.arguments;

import fr.traqueur.commands.argument.ArgumentType;
import fr.traqueur.commands.argument.ParseResult;
import fr.traqueur.commands.message.MessageKeys;
import fr.traqueur.commands.suggestion.Suggestion;
import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.models.Upgrade;
import fr.traqueur.morebees.api.settings.UpgradeSettings;
import org.bukkit.command.CommandSender;

import java.util.List;

public class UpgradeArgument implements ArgumentType<CommandSender, Upgrade> {

    private final BeePlugin plugin;

    public UpgradeArgument(BeePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public Class<Upgrade> valueType() {
        return Upgrade.class;
    }

    @Override
    public ParseResult<Upgrade> parse(CommandSender sender, String input) {
        return this.plugin.getSettings(UpgradeSettings.class).getUpgrade(input)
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
        return this.plugin.getSettings(UpgradeSettings.class).upgrades().stream().map(Upgrade::id).toList();
    }
}
