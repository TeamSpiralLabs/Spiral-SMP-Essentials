package dev.spiralsmp.plugin.managers;

import org.bukkit.configuration.file.YamlConfiguration;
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
    void warningHistoryPersistsAndClearsAcrossReload(@TempDir Path tempDir) {
        File dataFile = tempDir.resolve("data.yml").toFile();
        UUID playerId = UUID.randomUUID();

        WarnManager first = new WarnManager(dataFile, LOGGER);
        assertEquals(0, first.getWarns(playerId));
        assertEquals(1, first.addWarn(playerId, "Spamming chat", "AdminOne"));
        assertEquals(2, first.addWarn(playerId, "Griefing", "AdminTwo"));

        WarnManager reloaded = new WarnManager(dataFile, LOGGER);
        assertEquals(2, reloaded.getWarns(playerId));
        var history = reloaded.getWarnHistory(playerId);
        assertEquals(2, history.size());
        assertEquals("Spamming chat", history.get(0).reason());
        assertEquals("AdminOne", history.get(0).issuer());
        assertEquals("Griefing", history.get(1).reason());

        assertEquals(2, reloaded.clearWarns(playerId));
        assertEquals(0, reloaded.getWarns(playerId));

        WarnManager afterClear = new WarnManager(dataFile, LOGGER);
        assertEquals(0, afterClear.getWarns(playerId));
    }

    @Test
    void legacyIntegerWarningsMigrateCleanly(@TempDir Path tempDir) throws Exception {
        File dataFile = tempDir.resolve("data.yml").toFile();
        UUID playerId = UUID.randomUUID();

        YamlConfiguration legacy = new YamlConfiguration();
        legacy.set("warnings." + playerId, 3);
        legacy.save(dataFile);

        WarnManager manager = new WarnManager(dataFile, LOGGER);
        assertEquals(3, manager.getWarns(playerId));
        assertEquals(3, manager.getWarnHistory(playerId).size());
    }
}
