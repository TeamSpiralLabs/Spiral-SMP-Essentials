package dev.spiralsmp.plugin.managers;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Path;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class LocationManagerTest {
    private static final Logger LOGGER = Logger.getLogger("LocationManagerTest");

    @Test
    void hubAndHomesPersistAcrossReloadAndDelete(@TempDir Path tempDir) {
        File storage = tempDir.resolve("locations.yml").toFile();
        UUID playerId = UUID.randomUUID();

        LocationManager manager = new LocationManager(storage, LOGGER);
        assertNull(manager.getStoredHub());
        assertNull(manager.getStoredHome(playerId));

        var hub = new LocationManager.StoredLocation("world", 10.5, 64.0, -25.5, 90.0f, 5.0f);
        var home = new LocationManager.StoredLocation("world", 250.25, 72.0, -840.75, 180.0f, -12.0f);

        manager.setHub(hub);
        manager.setHome(playerId, home);

        LocationManager reloaded = new LocationManager(storage, LOGGER);
        assertEquals(hub, reloaded.getStoredHub());
        assertEquals(home, reloaded.getStoredHome(playerId));

        assertTrue(reloaded.deleteHome(playerId));
        assertFalse(reloaded.deleteHome(playerId));

        LocationManager afterDelete = new LocationManager(storage, LOGGER);
        assertEquals(hub, afterDelete.getStoredHub());
        assertNull(afterDelete.getStoredHome(playerId));
    }
}
