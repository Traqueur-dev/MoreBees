package fr.traqueur.morebees.settings;

import fr.traqueur.morebees.api.Messages;
import fr.traqueur.structura.exceptions.StructuraException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MessagesFileTest {

    private static final String DEFAULT_RELOAD = "<green>Configuration reloaded successfully!";

    @TempDir
    private Path folder;

    // Messages is shared by all the tests
    @AfterEach
    void restoreDefaults() throws IOException {
        this.file("").load();
    }

    @Test
    void aMissingMessageKeepsTheOthers() throws IOException {
        MessagesFile file = this.file("""
                egg-command-desc: "un oeuf"
                upgrade-command-success: "amélioration donnée"
                """);

        file.load();

        assertEquals("un oeuf", Messages.EGG_COMMAND_DESC.raw());
        assertEquals("amélioration donnée", Messages.UPGRADE_COMMAND_SUCCESS.raw());
        assertEquals(DEFAULT_RELOAD, Messages.RELOAD_SUCCESS.raw());
        assertEquals(Messages.values().length - 2, file.missingKeys().size());
        assertTrue(file.missingKeys().contains("reload-success"));
        assertFalse(file.missingKeys().contains("egg-command-desc"));
    }

    @Test
    void aMessageRemovedBeforeAReloadGetsItsDefaultTextBack() throws IOException {
        this.file("reload-success: \"ok\"").load();
        assertEquals("ok", Messages.RELOAD_SUCCESS.raw());

        this.file("egg-command-desc: \"un oeuf\"").load();
        assertEquals(DEFAULT_RELOAD, Messages.RELOAD_SUCCESS.raw());
    }

    @Test
    void aWrongKeyIsReportedAndTheOtherMessagesAreRead() throws IOException {
        MessagesFile file = this.file("""
                relod-success: "ok"
                egg-command-desc: "un oeuf"
                """);

        StructuraException error = assertThrows(StructuraException.class, file::load);

        assertTrue(error.getMessage().contains("messages.yml:1"), error.getMessage());
        assertTrue(error.getMessage().contains("did you mean 'reload-success'?"), error.getMessage());
        assertEquals("un oeuf", Messages.EGG_COMMAND_DESC.raw());
    }

    @Test
    void anEmptyFileGivesTheDefaultMessages() throws IOException {
        MessagesFile file = this.file("# nothing yet");

        file.load();

        assertEquals(DEFAULT_RELOAD, Messages.RELOAD_SUCCESS.raw());
        assertEquals(Messages.values().length, file.missingKeys().size());
    }

    private MessagesFile file(String content) throws IOException {
        return new MessagesFile(Files.writeString(this.folder.resolve("messages.yml"), content));
    }
}
