package dev.spiralsmp.plugin.managers;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class BackupManagerTest {
    private static final Logger LOGGER = Logger.getLogger("BackupManagerTest");

    @Test
    void cleanupRetainsNewestBackupsAndIgnoresOtherFiles(@TempDir Path tempDir) throws Exception {
        List<String> names = List.of(
                "backup_2026-12-20_10-00-00.zip",
                "backup_2026-12-20_11-00-00.zip",
                "backup_2026-12-20_12-00-00.zip",
                "backup_2026-12-20_13-00-00.zip",
                "manual-notes.txt"
        );
        for (String name : names) {
            Files.writeString(tempDir.resolve(name), "data");
        }

        BackupManager.cleanupOldBackups(tempDir, 2, LOGGER);

        assertFalse(Files.exists(tempDir.resolve("backup_2026-12-20_10-00-00.zip")));
        assertFalse(Files.exists(tempDir.resolve("backup_2026-12-20_11-00-00.zip")));
        assertTrue(Files.exists(tempDir.resolve("backup_2026-12-20_12-00-00.zip")));
        assertTrue(Files.exists(tempDir.resolve("backup_2026-12-20_13-00-00.zip")));
        assertTrue(Files.exists(tempDir.resolve("manual-notes.txt")));
    }

    @Test
    void cleanupSkipsDeletionWhenMaxLimitIsZeroOrNegative(@TempDir Path tempDir) throws Exception {
        Path backup = tempDir.resolve("backup_2026-12-20_13-00-00.zip");
        Files.writeString(backup, "data");

        BackupManager.cleanupOldBackups(tempDir, 0, LOGGER);
        BackupManager.cleanupOldBackups(tempDir, -1, LOGGER);

        assertTrue(Files.exists(backup));
    }

    @Test
    void resolveExclusionsIncludesBackupFolderAndConfiguredPaths(@TempDir Path serverRoot) {
        Path backups = serverRoot.resolve("backups");
        Set<Path> exclusions = BackupManager.resolveExclusions(
                serverRoot,
                backups,
                List.of("libraries", "logs", "../outside-root", "")
        );

        assertTrue(exclusions.contains(backups.normalize()));
        assertTrue(exclusions.contains(serverRoot.resolve("libraries").normalize()));
        assertTrue(exclusions.contains(serverRoot.resolve("logs").normalize()));
        assertFalse(exclusions.contains(serverRoot.resolve("../outside-root").normalize()));
    }
}
