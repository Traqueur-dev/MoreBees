package fr.traqueur.morebees.settings;

import fr.traqueur.morebees.api.Messages;
import fr.traqueur.structura.api.Source;
import fr.traqueur.structura.api.Structura;
import fr.traqueur.structura.exceptions.StructuraException;
import org.yaml.snakeyaml.Yaml;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * The messages.yml of the server, read on top of the one in the jar.
 */
public record MessagesFile(Path path) {

    private static final String DEFAULTS = "/messages.yml";

    /**
     * Fills {@link Messages}. A message missing from the file gets its default text.
     *
     * @throws StructuraException if the file has mistakes. When only some lines are wrong, the other messages are filled
     */
    public void load() {
        Structura.builder()
                .collectErrors(true)
                .strictKeys(true)
                .build()
                .parseEnum(List.of(Source.ofResource(MessagesFile.class, DEFAULTS), Source.of(this.path)), Messages.class);
    }

    /**
     * Gets the keys of the messages that are not in the file, in the order of {@link Messages}.
     */
    public List<String> missingKeys() {
        Map<String, Object> messages = new Yaml().load(Source.of(this.path).text());
        return Arrays.stream(Messages.values())
                .map(Structura::keyOf)
                .filter(key -> messages == null || !messages.containsKey(key))
                .toList();
    }
}
