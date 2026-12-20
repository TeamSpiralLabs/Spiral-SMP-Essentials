package dev.spiralsmp.plugin.managers;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class IgnoreManagerTest {
    private static final Logger LOGGER = Logger.getLogger("IgnoreManagerTest");

    @Test
    void toggleIgnorePersistsAcrossReloadAndRejectsSelf(@TempDir Path tempDir) {
        File storage = tempDir.resolve("ignores.yml").toFile();
        UUID owner = UUID.randomUUID();
        UUID target = UUID.randomUUID();

        IgnoreManager manager = new IgnoreManager(storage, LOGGER);
        assertFalse(manager.toggleIgnore(owner, owner));
        assertTrue(manager.toggleIgnore(owner, target));
        assertTrue(manager.isIgnoring(owner, target));
        assertEquals(1, manager.getIgnored(owner).size());

        IgnoreManager reloaded = new IgnoreManager(storage, LOGGER);
        assertTrue(reloaded.isIgnoring(owner, target));

        assertFalse(reloaded.toggleIgnore(owner, target));
        assertFalse(reloaded.isIgnoring(owner, target));

        IgnoreManager afterRemove = new IgnoreManager(storage, LOGGER);
        assertFalse(afterRemove.isIgnoring(owner, target));
        assertTrue(afterRemove.getIgnored(owner).isEmpty());
    }

    @Test
    void concurrentToggleAndReadDoesNotThrow(@TempDir Path tempDir) throws Exception {
        File storage = tempDir.resolve("ignores.yml").toFile();
        IgnoreManager manager = new IgnoreManager(storage, LOGGER);
        UUID owner = UUID.randomUUID();
        UUID target = UUID.randomUUID();

        int threads = 6;
        CountDownLatch start = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(threads)) {
            var futures = new java.util.ArrayList<java.util.concurrent.Future<?>>();
            for (int t = 0; t < threads; t++) {
                final int worker = t;
                futures.add(pool.submit(() -> {
                    start.await();
                    for (int i = 0; i < 30; i++) {
                        if (worker % 2 == 0) {
                            manager.toggleIgnore(owner, target);
                        } else {
                            manager.isIgnoring(owner, target);
                            manager.getIgnored(owner);
                        }
                    }
                    return null;
                }));
            }
            start.countDown();
            for (var future : futures) {
                future.get(10, TimeUnit.SECONDS);
            }
            pool.shutdown();
        }
    }
}
