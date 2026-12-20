package dev.spiralsmp.plugin.managers;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Path;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class WarnManagerTest {
    private static final Logger LOGGER = Logger.getLogger("WarnManagerTest");

    @Test
    void warningsPersistAcrossReloadAndEmptyFileLoadsSafely(@TempDir Path tempDir) {
        File dataFile = tempDir.resolve("data.yml").toFile();
        UUID playerId = UUID.randomUUID();

        WarnManager first = new WarnManager(dataFile, LOGGER);
        assertEquals(0, first.getWarns(playerId));
        assertEquals(1, first.addWarn(playerId));
        assertEquals(2, first.addWarn(playerId));

        WarnManager reloaded = new WarnManager(dataFile, LOGGER);
        assertEquals(2, reloaded.getWarns(playerId));
    }
}
