package fr.traqueur.morebees.commands.arguments;

import fr.traqueur.ingenia.api.MachineType;
import fr.traqueur.morebees.machines.BeeMachines;
import fr.traqueur.commands.argument.ArgumentType;
import fr.traqueur.commands.argument.ParseResult;
import fr.traqueur.commands.message.MessageKeys;
import fr.traqueur.commands.suggestion.Suggestion;
import org.bukkit.command.CommandSender;
import java.util.List;

public class MachineArgument implements ArgumentType<CommandSender, MachineType> {

    private final BeeMachines machines;

    public MachineArgument(BeeMachines machines) {
        this.machines = machines;
    }

    @Override
    public Class<MachineType> valueType() {
        return MachineType.class;
    }

    @Override
    public ParseResult<MachineType> parse(CommandSender sender, String input) {
        return this.machines.get(input)
                .map(ParseResult::success)
                .orElseGet(() -> ParseResult.failure(MessageKeys.ARGUMENT_CHOICE_INVALID
                        .with("input", input)
                        .with("choices", String.join(", ", this.machines.ids()))));
    }

    @Override
    public List<Suggestion> suggest(CommandSender sender, String input) {
        return this.machines.ids().stream().map(Suggestion::of).toList();
    }
}
